# M0 · Validación

Fecha: 25-11-2026. Se hizo el 14-12-2026. Hay que terminarlo antes de escribir código. Cada punto tiene su anexo en [`m0/`](m0/), con las fuentes y lo que no se pudo comprobar. Las preguntas frecuentes se citan por la **v1.4** (14-12-2026), que baja un número a cada pregunta respecto a la v1.3.

## 1. ¿Puedo usar el entorno de pruebas de la AEAT?

Anexo: [`m0/01-entorno-de-pruebas-y-normativa.md`](m0/01-entorno-de-pruebas-y-normativa.md).

**Lo que dicen los documentos:**

- Basta un certificado de persona física de la FNMT, sin darse de alta en nada. El Portal de Pruebas Externas se usa «de forma totalmente libre, con la única condición de autenticarse mediante un certificado electrónico», solo para pruebas puntuales.
- Los envíos van a `https://prewww1.aeat.es/wlpl/TIKE-CONT/ws/SistemaFacturacion/VerifactuSOAP`. `prewww2` solo sirve el WSDL, los XSD y el cotejo del QR, y para eso no hace falta certificado.
- **Solo puedo enviar como emisor con mi propio NIF.** `IDEmisorFactura` tiene que coincidir con el obligado de la cabecera (error 1108), y este tiene que estar en el censo (4104). El certificado tiene que ser suyo o de su representante (4112). Las empresas inventadas de la demo no pueden ir a la AEAT por ninguna vía.
- Un destinatario con un NIF que no está en el censo se rechaza si va como `NIF` (1193). Si va en `IDOtro` con `IDType 07`, se acepta con errores (2001) y hay que subsanarlo. Las simplificadas (F2) van sin destinatario.
- El cotejo del QR de pruebas es público: se probó con la factura de ejemplo de la AEAT y respondió «Encontrada».

**Decisión del 14-12-2026: sin certificado.** No pido el certificado de la FNMT, así que huella no envía nada a la AEAT. Todo va contra un simulador propio ([ADR-002](adr/002-entorno-de-pruebas-y-simulador.md)).

- El certificado solo servía para enviar al entorno de pruebas. Para la documentación, los XSD, el cotejo del QR, los tests y la demo no hace falta.
- **Se pierde** la prueba de que la AEAT acepta los registros de huella. Las dudas que no resuelve la documentación se quedan como supuestos del simulador: `12.1` frente a `12.10`, `Z` frente a `+00:00` y los textos exactos de las respuestas.
- **Comprobaciones externas que quedan, sin certificado:**
  - los cuatro vectores oficiales de la huella;
  - la validación del XML contra los XSD;
  - los ejemplos de petición de la AEAT;
  - el cotejo público del QR con la factura de ejemplo.
- Si algún día hay certificado, el guion de la prueba está en el anexo (§A.3, cómo pedirlo; §A.4, qué enviar) y el ADR-002 dice cómo añadir el entorno real.

## 2. ¿Tengo los documentos técnicos y sus versiones?

**Hecho.** Anexo: [`m0/02-documentos.md`](m0/02-documentos.md). Versiones en [`fuentes.md`](fuentes.md).

- Diseño de registro v1.0 (28-10-2024), validaciones y errores v1.2.2 (08-04-2026) y preguntas frecuentes v1.4 (14-12-2026). La descripción de los servicios web (v1.0.3), la huella (v0.1.2) y el QR (v0.5.0) siguen igual.
- **El WSDL, los XSD y `errores.properties` se descargan sin certificado.** Copias en [`../m0/aeat/`](../m0/aeat/).
- Lo que más condiciona el diseño:
  - Un registro rechazado no queda guardado en la AEAT. Uno aceptado con errores sí, y hay que subsanarlo.
  - Un alta repetida da el 3000, con el estado del registro que ya existía: así se reconoce un reintento.
  - La AEAT no rechaza una cadena rota, solo avisa: el control es cosa nuestra.
  - Tolerancia de ±10 € en la cuota de cada línea (rechazo 1142) y en los totales (aviso 2005/2006).
  - Una F2 no puede pasar de 3.000 € (1150).

## 3. ¿Me salen las huellas de los ejemplos oficiales?

**Hecho.** Anexo: [`m0/03-huellas.md`](m0/03-huellas.md).

- Las tres huellas del documento salen idénticas con [`../m0/huellas.mjs`](../m0/huellas.mjs). También sale la del registro de ejemplo de la AEAT, que sirve como cuarto vector.
- [`../m0/huellas.jsh`](../m0/huellas.jsh), en Java, está escrito y revisado, pero sin ejecutar porque no hay JDK.
- Las reglas que más fallan, comprobadas con [`../m0/experimentos-huella.mjs`](../m0/experimentos-huella.mjs):
  - `Huella=` vacío en el primer registro;
  - `12.1` y `12.10` dan huellas distintas, así que el importe de la huella tiene que ser el mismo texto que el del XML;
  - `Z`, los milisegundos o cambiar el huso cambian la huella;
  - `String.trim()` de Java y `trim()` de JS no quitan los mismos caracteres;
  - UTF-8 siempre.

## 4. ¿Cómo se encadena con varias empresas?

**Hecho.** Anexo: [`m0/04-05-multiempresa-y-fiscal.md`](m0/04-05-multiempresa-y-fiscal.md), parte A.

- **Una cadena por empresa** (Orden HAC/1177/2024, arts. 2.b y 7.c). Cada empresa es un «SIF virtual» con su propio `NumeroInstalacion`, que no se reutiliza nunca (FAQ nº 3). Todas las series de una empresa comparten su cadena.
- El bloqueo es por cadena, no por serie: dos facturas de la misma empresa en series distintas se generan de una en una, y empresas distintas van en paralelo.
- En cada registro va `SistemaInformatico`, que no entra en la huella:
  - nombre y NIF del productor;
  - `huella` y `HU`;
  - la versión de la *build*;
  - el número de instalación de la empresa;
  - `TipoUsoPosibleSoloVerifactu = S` y `TipoUsoPosibleMultiOT = S`;
  - `IndicadorMultiplesOT`, que lo calcula el sistema.
- Cada envío lleva un solo obligado, así que los lotes van por empresa.
- La empresa activa tiene que verse siempre (art. 2.d).
- **Privacidad:** el nombre y el NIF del productor van en cada registro. Como no se envía nada a la AEAT (punto 1), todos los NIF del proyecto son los de ejemplo de la AEAT o inventados. El productor es configurable.
- **Corrección a la propuesta:** en modo VERI\*FACTU, la comprobación del registro anterior (art. 7.i) y el verificador de la cadena (6.e) **son voluntarios** (art. 3 de la orden). Se hacen igual, pero no hay que presentarlos como obligatorios.

## 5. ¿Qué parte de la normativa fiscal cubre la primera versión?

**Hecho.** Anexo: [`m0/04-05-multiempresa-y-fiscal.md`](m0/04-05-multiempresa-y-fiscal.md), parte B.

| Entra en la v1 | Queda fuera |
|---|---|
| F1 (completa) y F2 (simplificada sin destinatario, hasta 400 €, o 3.000 € en las actividades del art. 4.2 del RD 1619/2012) | F3 (sustitución de simplificadas) |
| R1, R4 y R5, **por diferencias**, una rectificativa por factura | R2 y R3 (concurso e incobrables), rectificación por sustitución, *rappels* |
| Anulación (solo facturas expedidas por error o de prueba) y subsanación | — |
| IVA (`01`), régimen general (`01`), sujeta y no exenta (`S1`), al 21, 10 o 4 %, con varios tipos por factura y un catálogo con fechas de vigencia | Exentas, no sujetas, inversión del sujeto pasivo, recargo de equivalencia, el resto de claves de régimen, IGIC e IPSI |
| Retención de IRPF del 15 o el 7 % en F1 y sus rectificativas. No entra en el registro ni en el importe total (FAQ nº 19): la factura muestra «Total factura» y «Total a pagar» | Otras retenciones y suplidos |
| Un destinatario con NIF español; euros; series por tipo; serie de pruebas | Destinatarios extranjeros o varios, facturas emitidas por el destinatario o por terceros |

A 14-12-2026 los tipos de IVA son 21, 10 y 4 %. Los temporales de 2026 eran para la energía, que queda fuera de alcance.

## 6. ¿Qué existe ya?

**Hecho.** Anexo: [`m0/06-soluciones-existentes.md`](m0/06-soluciones-existentes.md).

- El núcleo VERI\*FACTU está resuelto en abierto en casi todos los lenguajes:
  - [mdiago/VeriFactu](https://github.com/mdiago/VeriFactu) en C#;
  - [josemmo/Verifactu-PHP](https://github.com/josemmo/Verifactu-PHP);
  - [invopop/gobl.es.verifactu](https://github.com/invopop/gobl.es.verifactu) en Go;
  - el módulo de Odoo de la OCA.
- **[lacre](https://github.com/manuel-umu/lacre)**, de septiembre de 2026, es un componente en Java 25 con el mismo stack que propongo: Spring Modulith, PostgreSQL de solo inserción, *outbox*, jqwik y WireMock. Ya resuelve la cadena y el envío. No tiene usuarios ni roles, no numera y no genera el PDF.
- Lo que no he visto en abierto es una **aplicación** de facturación multiempresa con roles por empresa (incluida una gestoría que solo consulta), numeración sin huecos probada con concurrencia, PDF con QR y auditoría. Eso es lo que aporta huella, y el README tiene que decirlo y citar a los demás.
- Los programas comerciales (Holded, Quipu y Contasimple) venden VERI\*FACTU «incluido» y no enseñan el estado de los envíos.
- De los issues salen problemas reales del entorno de pruebas:
  - el NIF y el nombre tienen que ser los del certificado;
  - hay caídas de horas;
  - el margen del reloj es de unos 240 s (2004);
  - a veces responde en HTML.

## 7. ¿Las ofertas piden lo que propongo?

**Hecho.** Anexo: [`m0/07-tecnologias.md`](m0/07-tecnologias.md).

- Muestra: 20 ofertas de desarrollo publicadas entre el 21-11 y el 14-12-2026. Todas se abrieron, 11 en la fuente original y 9 en un agregador.
- InfoJobs, LinkedIn e Indeed bloquean el acceso automático, así que faltan las ofertas que solo están allí.
- Cuántas ofertas piden cada cosa:

  | Tecnología | Ofertas |
  |---|---|
  | SQL | 9, más 2 genéricas |
  | Java | 7 |
  | Git | 7 |
  | Inglés | 6 |
  | REST | 5 |
  | Spring o Spring Boot | 4 |
  | Nube | 4 |
  | Microservicios | 3 |
  | React | 2 |
  | Angular | 1 |
  | Docker | 1 |
  | Keycloak u OIDC | 0 |
  | JPA o jOOQ | 0 |
  | JUnit | 0 |

- **El núcleo del stack encaja.** Keycloak no lo pide nadie: se queda, pero acotado a autenticar. La nube y el inglés faltaban en la propuesta.

## Resultados

| # | Comprobación | Resultado | Fecha | Notas |
|---|---|---|---|---|
| 1 | Acceso al entorno de pruebas de la AEAT | **Descartado:** sin certificado, por decisión mía | 14-12-2026 | Con certificado solo podría enviar con mi NIF. Todo va al simulador (ADR-002). El guion queda en el anexo por si cambia |
| 2 | Documentos técnicos y versiones | **Hecho:** todos leídos, con su versión | 14-12-2026 | El WSDL y los XSD no piden certificado; copias en `m0/aeat/`. Las preguntas frecuentes van por la v1.4 |
| 3 | Huellas de los ejemplos oficiales | **Hecho:** salen las tres, y la del registro de ejemplo | 14-12-2026 | Con Node. El script de Java, sin ejecutar (no hay JDK). Probar en la AEAT `12.1` frente a `12.10` |
| 4 | Encadenamiento con varias empresas | **Hecho:** una cadena y un número de instalación por empresa | 14-12-2026 | Bloqueo por cadena, no por serie. El 7.i es voluntario en VERI\*FACTU. Datos del productor fuera del repositorio |
| 5 | Subconjunto fiscal | **Hecho:** F1, F2, R1, R4 y R5 por diferencias; IVA general al 21, 10 y 4 %; IRPF del 15 y el 7 % | 14-12-2026 | Tabla en el punto 5 |
| 6 | Soluciones existentes | **Hecho:** 5 proyectos abiertos y 3 programas comerciales | 14-12-2026 | lacre (Java, mismo stack) ya resuelve la cadena y el envío. huella se diferencia como aplicación multiempresa con roles |
| 7 | Stack frente a las ofertas | **Hecho:** 20 ofertas; el núcleo encaja (Java, Spring Boot, SQL, REST y Git) | 14-12-2026 | Keycloak, 0 ofertas: se queda acotado. Faltaban la nube y el inglés. |

## Decisión

- **ADR-001**, [arquitectura y stack](adr/001-arquitectura-y-stack.md): *aceptada el 14-12-2026.* Monolito modular en Java 25 y Spring Boot, PostgreSQL, Angular fino y Keycloak solo para autenticar. Los roles por empresa viven en la base de datos de huella.
- **ADR-002**, [entorno de pruebas y simulador](adr/002-entorno-de-pruebas-y-simulador.md): *aceptada el 14-12-2026.* Solo un simulador propio, sin certificado, con el puerto preparado por si algún día se añade el entorno real.

El M0 quedó cerrado el 14-12-2026, al aceptar los dos ADR. Antes de escribir código del M1 hay que instalar el JDK 25 y un motor de contenedores (ADR-001).
