# ADR-002 · Entorno de pruebas de la AEAT: solo un simulador propio, sin certificado, con el puerto preparado para el entorno real

- **Estado:** aceptada el 14-12-2026
- **Fecha:** 14-12-2026, al cerrar el M0. Ese mismo día el usuario decidió no pedir un certificado electrónico.
- **Deciden:** el usuario y el asistente

## Contexto y problema

huella envía los registros de facturación al servicio web VERI\*FACTU de la AEAT. Hay que decidir contra qué se prueba y contra qué funciona la demo. Lo que encontró el M0 ([`m0-validacion.md`](../m0-validacion.md), puntos 1, 2 y 6):

- El entorno de pruebas (`prewww1.aeat.es`) exige un certificado electrónico: sin él responde 403. Se usa libremente, sin alta previa, pero solo para «pruebas puntuales» y no masivas.
- Aunque hubiera certificado, solo se podría enviar como emisor el NIF de su titular (errores 1108, 4104 y 4112). Las empresas de la demo son inventadas y la AEAT las rechazaría. Los destinatarios también se validan contra el censo (1193 y 2001).
- En los issues de otros proyectos aparecen caídas de horas, respuestas en HTML y bloqueos por uso abusivo (4141).
- Cada registro lleva el nombre y el NIF del productor y del emisor. Con el entorno real, serían los del desarrollador.
- **No hay certificado.** El usuario decidió el 14-12-2026 no pedirlo.
- Lo que sí es público, sin certificado:
  - el WSDL y los XSD;
  - el catálogo `errores.properties`;
  - los ejemplos de petición y el SoapFault de la descripción del servicio web;
  - el registro de ejemplo con su huella;
  - el **servicio de cotejo del QR** del entorno de pruebas, que responde «Encontrada» para las facturas de ejemplo de la AEAT.
- La consulta DGT V1042/2026 admite empresas ficticias durante el desarrollo, «siempre que permanezcan en entornos de prueba independientes».

¿Contra qué se ejecutan los tests, el CI y la demo, y cómo se comprueba que lo que se genera es lo que la AEAT espera?

## Factores de la decisión

- Sin certificado no se puede enviar nada al entorno real.
- Los tests y el CI tienen que ser deterministas y no depender de un servicio externo que se cae.
- La demo es multiempresa, con empresas inventadas, y tiene que funcionar siempre.
- Hay que probar los casos difíciles: rechazos parciales, tiempos agotados, errores 5xx, duplicados y `TiempoEsperaEnvio`.
- Hay que comprobar contra algo externo, no solo contra lo que yo entendí de la documentación.
- Ningún dato personal en el repositorio, en los logs del CI ni en la demo.

## Opciones consideradas

- **A. Solo el entorno real de pruebas de la AEAT.**
- **B. Solo un simulador propio**, con un puerto que permite añadir más tarde el adaptador real.
- **C. Híbrido:** el simulador para todo y el entorno real para la empresa del titular del certificado, en una prueba que se lanza a mano. Fue la primera propuesta del 14-12-2026.
- **D. Un simulador de terceros**, como [marcosvil01/verifactu-simulador](https://github.com/marcosvil01/verifactu-simulador), en JavaScript.

## Decisión

Opción elegida: **B, solo un simulador propio**. Sin certificado, A y C no son posibles. El simulador cumple los demás factores, y la comprobación externa se hace con todo lo que la AEAT publica sin certificado.

- **Un puerto y un adaptador.** El módulo de envío habla con un puerto `RemisionAeat`.
  - Su único adaptador es el **simulador**.
  - El cliente SOAP se genera a partir del WSDL (ADR-008) y se prueba contra el simulador y contra WireMock. Con una CA de pruebas propia se prueba el TLS mutuo, para que el código del certificado no quede sin probar.
  - La configuración no admite ninguna URL de la AEAT, ni de pruebas ni de producción.
- **El simulador** se construye a partir de la documentación oficial:
  - valida la petición contra los XSD de [`m0/aeat/`](../../m0/aeat/);
  - aplica las validaciones de negocio de la v1 con los códigos de `errores.properties`;
  - recalcula la huella y responde 2000 si no coincide;
  - detecta duplicados (3000), devuelve `TiempoEsperaEnvio` y lo hace cumplir;
  - tiene un modo de caos que se controla desde los tests: caída, tiempo agotado, 5xx, HTML en lugar de SOAP y rechazo parcial.

  Cada regla del simulador cita el apartado de la documentación o el issue del que sale. Lo que la documentación no aclara (por ejemplo, `12.1` frente a `12.10`) se documenta como supuesto.
- **Comprobaciones externas, sin certificado:**
  - la huella, con los cuatro vectores oficiales de [`m0/huellas.mjs`](../../m0/huellas.mjs);
  - el XML generado, validado contra los XSD y comparado con los ejemplos de petición de la descripción del servicio web y con `ejemploRegistro.xml`;
  - el QR: la URL que genera huella para la factura de ejemplo de la especificación del QR coincide con la oficial, y el cotejo público de pruebas responde «Encontrada» para ella. Es un test que se lanza a mano, porque depende de la red.
- **La demo** solo tiene empresas inventadas, con los NIF de ejemplo de la AEAT.

### Consecuencias

- Bien, porque los tests y el CI no dependen de la AEAT ni de un certificado.
- Bien, porque la prueba de caos del M3 se puede hacer.
- Bien, porque ningún dato personal sale del equipo.
- Mal, porque **nunca se comprueba que la AEAT acepte un registro de huella**. El simulador refleja mi lectura de la documentación, y donde esta no es clara puede equivocarse. Lo mitigan las comprobaciones externas de arriba, que cubren la huella, el XML y el QR, pero no las validaciones de negocio ni las respuestas reales.
- Mal, porque el README no podrá decir «funciona contra la AEAT». Dirá «sigue la documentación de la AEAT y pasa sus ejemplos oficiales», con la lista de supuestos del simulador.
- Pendiente: si algún día hay certificado, se escribe un ADR que sustituya a este por la opción C. El guion de la prueba ya está en [`m0/01-entorno-de-pruebas-y-normativa.md`](../m0/01-entorno-de-pruebas-y-normativa.md) §A.4 y el puerto ya existe.
- Pendiente: decidir en el M3 si el simulador vive dentro del monolito, como perfil, o como contenedor aparte en el Docker Compose (ADR-009).

### Confirmación

- Los cuatro vectores de la huella pasan en el CI (criterio del M2).
- Todo XML generado en los tests valida contra `SuministroLR.xsd`, y los ejemplos de petición de la AEAT pasan por el simulador con el resultado que dice la documentación (criterios del M2 y del M3).
- El simulador tiene un test por cada código de `errores.properties` que trata la v1.
- El CI falla si encuentra en el repositorio un NIF que no sea de los ejemplos de la AEAT, un `.p12`, un `.pfx` o una URL de envío de la AEAT.

## Pros y contras de las opciones

### A. Solo el entorno real

- Mal, porque sin certificado no se puede usar.
- Mal, porque aunque se pudiera, solo admitiría la empresa del titular, no deja provocar fallos y prohíbe el uso masivo.

### B. Solo un simulador propio

- Bien, por lo dicho en la decisión.
- Mal, porque no hay prueba de aceptación real.

### C. Híbrido

- Bien, porque sería la única prueba de aceptación real.
- Mal, porque necesita un certificado, que no se va a pedir, y pondría el NIF del desarrollador en cada registro enviado.

### D. Simulador de terceros

- Bien, porque ya existe y su tabla de reglas sirve de lista de comprobación para el propio.
- Mal, porque es de diciembre de 2026, tiene una estrella y está en otro lenguaje: depender de él es un riesgo.
- Mal, porque escribir el simulador propio es parte de lo que el proyecto quiere demostrar.

## Más información

- [`m0-validacion.md`](../m0-validacion.md), puntos 1, 2 y 6, y sus anexos [`m0/01-entorno-de-pruebas-y-normativa.md`](../m0/01-entorno-de-pruebas-y-normativa.md), [`m0/02-documentos.md`](../m0/02-documentos.md) (§3 a §5) y [`m0/06-soluciones-existentes.md`](../m0/06-soluciones-existentes.md) (§2).
- [`propuesta.md`](../propuesta.md), «Retos técnicos» 3 y «Riesgos».
- Relacionados: ADR-001 (arquitectura y stack), ADR-008 (cliente SOAP) y ADR-009 (*outbox* y planificación de los envíos).
