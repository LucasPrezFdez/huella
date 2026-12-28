# ADR-012 · Datos del productor y del emisor: el productor por configuración, las empresas en la base de datos, solo los NIF de ejemplo de la AEAT y ninguna declaración responsable

- **Estado:** propuesta
- **Fecha:** 14-12-2026, al empezar el M1
- **Deciden:** el usuario y el asistente

## Contexto y problema

Cada registro de facturación lleva dos identidades:

- **El productor del sistema**, en el bloque `SistemaInformatico`: `NombreRazon`, `NIF` o `IDOtro`, `NombreSistemaInformatico`, `IdSistemaInformatico`, `Version`, `NumeroInstalacion` y tres indicadores S/N. Va en cada alta y en cada anulación ([RD 1007/2023, arts. 10.1.o y 11.2.f](https://www.boe.es/buscar/act.php?id=BOE-A-2023-24840#a1-2); [Orden HAC/1177/2024](https://www.boe.es/buscar/act.php?id=BOE-A-2024-22138), anexo §2.6). No entra en la huella.
- **El emisor**, la empresa que factura: `ObligadoEmision` en la cabecera, `IDEmisorFactura`, `NombreRazonEmisor`, la URL del QR y el PDF.

Lo que ya está decidido o comprobado:

- huella no envía nada a la AEAT. La demo solo tiene empresas inventadas, con los NIF de ejemplo de la AEAT ([ADR-002](002-entorno-de-pruebas-y-simulador.md)). Su confirmación ya pide que el CI falle con cualquier otro NIF.
- El repositorio es público y no puede tener datos personales de nadie, tampoco del autor. Un NIF de persona física es un dato personal: el RGPD, art. 4.1, pone como ejemplo «un número de identificación» ([DOUE-L-2016-80807](https://www.boe.es/buscar/doc.php?id=DOUE-L-2016-80807)). El RD 1007/2023, art. 7, exige cumplir el RGPD si el sistema trata datos personales.
- El M0 proponía el productor por variables de entorno, «sin valor por defecto» ni en `application.yml` ni en `docker-compose.yml` ([anexo 04-05](../m0/04-05-multiempresa-y-fiscal.md), A.5). Lo escribió cuando el productor iba a ser el autor. Ahora el productor de la demo es un ejemplo de la AEAT, y el criterio de cierre del M1 pide que `docker compose up` arranque con datos de ejemplo.
- El XSD solo exige 9 caracteres en `NIFType`. El productor va con `NIF` o con `IDOtro`, nunca con el tipo 07 «No censado» (error 1221). El emisor solo admite `NIF` (`PersonaFisicaJuridicaESType`).
- Sin certificado no hay censo. El servicio «Comprobación de un NIF de terceros» de la AEAT pide Cl@ve Móvil, certificado o DNI electrónico. huella solo puede comprobar el formato.
- La AEAT publica muy pocos NIF en su documentación de VERI\*FACTU (tabla de la decisión). No he encontrado ningún rango de NIF reservado para pruebas en una fuente oficial.
- La declaración responsable está fuera de alcance ([propuesta](../propuesta.md), «Fuera de alcance»). El README avisa de que el proyecto no la tiene, y la propuesta pide un aviso «en el README y en la aplicación» («Riesgos»).

¿De dónde salen los datos del productor y de las empresas, qué NIF puede haber en el repositorio, en la demo y en los tests, cómo se validan, y qué se hace con la declaración responsable?

## Factores de la decisión

- **Ningún dato personal** en el repositorio, en los logs del CI ni en la demo (ADR-002), tampoco del autor.
- **No aparentar lo que no es:** huella no cumple todo el reglamento, porque no remite nada a la AEAT. Nada en el repositorio puede parecer una certificación.
- **Fidelidad:** el XML tiene que ser el mismo que iría a la AEAT y pasar el XSD y las reglas del simulador.
- **Un solo comando:** `docker compose up` arranca con datos de ejemplo (criterio del M1).
- **Nada por defecto que acabe en un registro real:** quien despliegue huella fuera de la demo tiene que configurar su productor a conciencia.
- **Lo hace una persona:** pocas reglas, y cada una con su test.

## Opciones consideradas

- **Productor:**
  - P1. Por configuración, sin valor por defecto en `application.yml`. El ejemplo de la AEAT solo en el perfil de ejemplo (`docker-compose.yml`, tests y demo).
  - P2. Por configuración, con el ejemplo de la AEAT como valor por defecto en `application.yml`.
  - P3. Identificado con `IDOtro` y un identificador inventado.
- **Declaración responsable:**
  - D1. Nada.
  - D2. Solo el aviso del README.
  - D3. El aviso del README y una página «Acerca de huella» en la aplicación, sin declaración ni plantilla.
  - D4. Una plantilla marcada «sin firmar, no válida».
- **NIF de los datos de ejemplo y de los tests:**
  - N1. Solo los NIF de ejemplo de la AEAT.
  - N2. NIF generados con el carácter de control correcto.
  - N3. Destinatarios con `IDOtro` de tipo 07 («No censado»).
  - N4. Seguir la serie de la AEAT (`89890003…`).
- **Validación del NIF:** V1, formato y carácter de control. V2, solo la longitud, como el XSD.
- **Regla del CI:**
  - C1. Falla con todo lo que tenga forma de NIF y no esté en la lista permitida.
  - C2. Falla solo si, además, el carácter de control es correcto.
  - C3. Sin regla.

## Decisión

Opción elegida: **P1, D3, N1, V1 y C1**, porque es la única combinación que no publica datos de nadie, no aparenta una certificación y deja la demo arrancando con un comando.

### Productor (bloque `SistemaInformatico`)

| Campo | De dónde sale | En el repositorio | Qué se valida al arrancar |
|---|---|---|---|
| `NombreRazon` | `huella.productor.nombre-razon` (variable `HUELLA_PRODUCTOR_NOMBRE_RAZON`) | Nada en `application.yml`. En el perfil de ejemplo, `CERTIFICADO UNO TELEMATICAS` | No vacío, hasta 120 caracteres |
| `NIF` | `huella.productor.nif` (`HUELLA_PRODUCTOR_NIF`) | En el perfil de ejemplo, `89890001K` | NIF o `IDOtro`, uno de los dos (error 1223). Normalizado y con el carácter de control correcto |
| `IDOtro` | `huella.productor.id-otro.codigo-pais`, `.id-type` e `.id` | No se usa | Tipo de 02 a 06, nunca 07 (1221). Con país `ES`, solo 03 ([validaciones v1.2.2](https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Validaciones_Errores_Veri-Factu.pdf), §3.1.5, pág. 17). `ID` hasta 20 caracteres |
| `NombreSistemaInformatico` | Constante del producto | `huella` | — |
| `IdSistemaInformatico` | Constante del producto | `HU` | Dos caracteres, cada uno una mayúscula sin Ñ o un dígito (§3.1.5; error 1177) |
| `Version` | La build (Maven, `build-info`) | La del `pom.xml` | Hasta 50 caracteres. Si falta, no arranca |
| `TipoUsoPosibleSoloVerifactu` y `TipoUsoPosibleMultiOT` | Constantes del producto | `S` y `S` | — |
| `NumeroInstalacion` e `IndicadorMultiplesOT` | ADR-013 | — | — |

- El par `89890001K` y `CERTIFICADO UNO TELEMATICAS` es el del bloque `SistemaInformatico` del registro de ejemplo de la AEAT ([`m0/aeat/ejemplos/ejemploRegistro.xml`](../../m0/aeat/ejemplos/ejemploRegistro.xml)).
- Si falta el productor o no es válido, la aplicación no arranca y dice qué campo falla. El NIF del productor no se escribe en los logs.
- El productor no se edita desde la aplicación: es de la instalación, no de una empresa.
- Los dos indicadores son constantes porque describen el producto. Son lo mismo que diría su declaración responsable (Orden, art. 15.1.e y f).
- Cada registro guarda el bloque tal como se generó (M2). Un cambio de configuración solo afecta a los registros nuevos.

### Emisores (las empresas)

- Viven en la base de datos: razón social (hasta 120 caracteres), NIF español y domicilio ([RD 1619/2012](https://www.boe.es/buscar/act.php?id=BOE-A-2012-14696), art. 6.1.c a e). La forma del NIF dice si es persona física o jurídica.
- El NIF se fija al dar de alta la empresa y no cambia (anexo 04-05, A.4.9). Es único en la instalación, porque los centros de facturación independientes están fuera de alcance.
- La razón social y el domicilio los cambia el **Administrador de la empresa**, y cada cambio deja un evento de auditoría. Facturación y Consulta los ven, pero no los cambian.
- Un cambio solo afecta a las facturas y registros nuevos. `NombreRazonEmisor` no entra en la huella, así que la cadena no se rompe.
- Los clientes siguen las mismas reglas de NIF. Además, su NIF no puede ser el de la empresa que factura (la parte del error 1193 que se puede comprobar sin censo).

### NIF en el repositorio, la demo y los tests

La **lista permitida** es un único fichero del repositorio. Recoge los NIF de ejemplo que publica la AEAT en su documentación de VERI\*FACTU y que usa huella, cada uno con el documento donde aparece:

| NIF | Carácter de control | Uso en huella | Dónde lo publica la AEAT |
|---|---|---|---|
| `89890001K` | Correcto | Productor de ejemplo, empresa 1 y cliente de la empresa 2 | Especificaciones de la huella v0.1.2, del QR v0.5.0 y de la firma v0.1.5 (con su `ejemploRegistro.xml`), y servicio de validación no VERI\*FACTU v0.2 |
| `89890002E` | Correcto | Empresa 2 y cliente de la empresa 1 | Especificaciones de la firma v0.1.5 (con su `ejemploRegistro.xml`), descripción de los servicios web v1.0.3 y servicio de validación no VERI\*FACTU v0.2 |
| `89890001Z` | Incorrecto: le toca la K | Tests de NIF mal formado | Servicio de validación no VERI\*FACTU v0.2, págs. 22 y 28, como ejemplo del error 1123, «El formato del NIF es incorrecto» |

- La descripción de los servicios web v1.0.3 (anexo IV, págs. 95 y 97) cita además un NIF de sociedad cuyo carácter de control no cuadra. No se copia ni entra en la lista: huella no lo necesita, y con otro carácter de control podría ser de una empresa real.
- La empresa 1 se llama `CERTIFICADO UNO TELEMATICAS` y la empresa 2, `CERTIFICADO DOS TELEMATICAS`, como en los ejemplos de la AEAT.
- La demo tiene dos empresas. Cada una tiene un cliente con NIF, que es la otra. El resto de ventas son simplificadas (F2), sin destinatario.
- El simulador (M3) usa la lista como censo: los dos NIF válidos están «censados» con su nombre. Para probar un NIF no censado, el test lo quita del censo en vez de inventar otro.
- Los tests no escriben NIF nuevos. Los casos mal formados se derivan en el propio test de los de la lista: otra letra, minúsculas, espacios, puntos, guiones o el prefijo `ES`.
- No hay ningún NIF de sociedad de ejemplo con el carácter de control correcto. Los tests del algoritmo de sociedades, NIE y NIF K, L y M generan el número en memoria, dentro de un tipo de test cuyo `toString` lo enmascara. Así un fallo no lo imprime en el log público del CI.
- Con el perfil de la demo, el validador solo admite NIF de la lista. Nadie que pruebe la demo puede guardar su NIF real.

### Validación del NIF

- Se normaliza antes de validar y se guarda normalizado: mayúsculas, sin espacios, puntos ni guiones, y sin el prefijo `ES`. Las minúsculas cambian la huella y la AEAT rechaza el prefijo ([anexo 06](../m0/06-soluciones-existentes.md), §2.2).
- Formas y carácter de control:
  - **DNI:** 8 dígitos y una letra. La letra es la de la posición «número módulo 23» en `TRWAGMYFPDXBNJZSQVHLCKE` (Ministerio del Interior; sin verificar en la fuente, ver las notas).
  - **NIE:** X, Y o Z, 7 dígitos y una letra. X, Y y Z valen 0, 1 y 2 delante de los dígitos, y se aplica el mismo cálculo.
  - **K, L y M** ([RD 1065/2007, arts. 19.2 y 20.2](https://www.boe.es/buscar/act.php?id=BOE-A-2007-15984#a19)): letra, 7 dígitos y letra. El cálculo se hace sobre los 7 dígitos.
  - **Sociedades y entidades** ([Orden EHA/451/2008, arts. 2 a 5](https://www.boe.es/buscar/act.php?id=BOE-A-2008-3580#a2)): la letra de la forma jurídica (A, B, C, D, E, F, G, H, J, N, P, Q, R, S, U, V o W), 7 dígitos y un carácter de control. Se suman los dígitos de las posiciones pares y las cifras del doble de los de las impares, y el control es 10 menos las unidades de la suma, módulo 10. Es un dígito para A–H, J, U y V, y una letra de `JABCDEFGHI` para N, P, Q, R, S y W. **Sin fuente primaria:** la orden solo dice «un carácter de control» (ver las notas).
- Lo que no se puede comprobar sin el censo: que el NIF exista, que esté de alta y no revocado, que el nombre coincida con el del censo y que el cliente sea quien dice. En la AEAT son los errores 4104, 4107, 1109, 1110, 1193 y 2001. El simulador los imita con la lista.

### Regla del CI

- Un paso del CI recorre los ficheros del repositorio y los mensajes de los commits del pull request. Busca todo lo que tenga forma de NIF: DNI, NIE, K, L y M, y sociedades, con o sin puntos, guiones, espacios o prefijo `ES`, en mayúsculas o en minúsculas.
- Compara después de normalizar, porque los experimentos del M0 usan `89890001K` en minúsculas.
- Falla si encuentra uno que no esté en la lista, **tenga o no el carácter de control correcto**. Un DNI real con la letra mal sigue siendo el número de alguien.
- Hoy el repositorio la pasa: una búsqueda con esa forma solo encuentra `89890001K` y `89890002E`.
- Los falsos positivos (un hash, un identificador) van a un fichero de excepciones, con el fichero, el valor y el motivo.
- El test de la regla construye su NIF de prueba al ejecutarse, para no escribirlo en el repositorio.
- Es la regla que pide la confirmación del ADR-002, junto con la de los `.p12`, los `.pfx` y las URL de envío de la AEAT.

### Declaración responsable

No hay declaración ni plantilla. Hay dos avisos:

- El del README, con una frase más: «Quien lo adapte para facturar de verdad pasa a ser su productor y tiene que hacer su propia declaración».
- Una página «Acerca de huella» en el menú de ayuda. Es donde iría la declaración: «dentro del propio sistema» y «accesible por el usuario de forma rápida, fácil e intuitiva» ([Orden, art. 15.3](https://www.boe.es/buscar/act.php?id=BOE-A-2024-22138#a1-7)), en un menú «como por ejemplo "Ayuda"» (preguntas frecuentes de la sede). Muestra los datos del bloque `SistemaInformatico` que la aplicación pone en cada registro y dice: «Este sistema no tiene declaración responsable (RD 1007/2023, art. 13). No envía nada a la AEAT y no sirve para facturar».

Por qué:

- El reglamento se aplica a los productores «en las cuestiones relativas a sus respectivas actividades de producción y comercialización de los sistemas informáticos puestos a disposición de los obligados tributarios» ([RD 1007/2023, art. 3.2](https://www.boe.es/buscar/act.php?id=BOE-A-2023-24840#a3)). huella no se pone a disposición de nadie para facturar: no admite URL de la AEAT y avisa de que no sirve.
- El art. 13 obliga al productor a «certificar, mediante una declaración responsable, que el sistema informático cumple» ([art. 13.1](https://www.boe.es/buscar/act.php?id=BOE-A-2023-24840#a1-5)). La AEAT lo pide a «cada sistema en operación» ([preguntas frecuentes de la sede](https://sede.agenciatributaria.gob.es/Sede/iva/sistemas-informaticos-facturacion-verifactu/preguntas-frecuentes/certificacion-sistemas-informaticos-declaracion-responsable.html), actualizadas el 10-12-2026). huella nunca está en operación.
- Si alguien lo pone en operación, la declaración es suya: «La empresa que efectúe la programación del código o integre partes de otro software, ya sea o no de código abierto, debe realizar la declaración responsable» (misma página). De ahí la frase nueva del README.
- La declaración «solo debe incorporarse a un producto SIF instalado que cumpla con el RD 1007/2023 (es decir, adaptado)», y certificar uno que no cumple «sería sancionable» ([preguntas frecuentes de los desarrolladores v1.4](https://sede.agenciatributaria.gob.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/FAQs-Desarrolladores.pdf), nº 2, pág. 8). huella no cumple, porque no remite los registros.
- Una plantilla tendría que llevar la frase del art. 15.1.k de la orden («hace constar que dicho sistema informático […] cumple»), que en huella sería falsa. También el nombre, el NIF y la dirección postal del productor (15.1.h a j), que serían los del autor. Con marcadores, sería una copia del ejemplo que ya publica la AEAT.

### Consecuencias

- Bien, porque ni el repositorio, ni el CI, ni la demo tienen un NIF de nadie, y el autor no aparece en ningún registro.
- Bien, porque quien despliegue huella fuera del perfil de ejemplo tiene que configurar su productor. Sin él no arranca.
- Bien, porque los NIF y los nombres son los de la AEAT, y el XML de huella se puede comparar campo a campo con sus ejemplos.
- Bien, porque una sola lista sirve para tres cosas: la regla del CI, el validador de la demo y el censo del simulador.
- Bien, porque la página «Acerca de» enseña dónde iría la declaración (Orden, art. 15.3) sin certificar nada.
- Mal, porque solo hay dos NIF válidos. La demo tiene dos empresas, las dos con NIF de persona física, y cada una tiene un solo cliente con NIF.
- Mal, porque los nombres de ejemplo de la AEAT son poco vistosos para una demo.
- Mal, porque sin censo la validación solo detecta errores de formato.
- Mal, porque la regla del CI dará falsos positivos que habrá que anotar. Además, actúa después del *push*, cuando la rama ya es pública.
- Pendiente: quién da de alta una empresa nueva. Propuesta: un rol de la instalación que no ve facturas. Se decide con los roles del M1.
- Pendiente: abrir en un navegador la página del Ministerio del Interior sobre la letra del DNI y del NIE (a las herramientas automáticas les devuelve 403), y buscar una fuente primaria del carácter de control de las sociedades.
- Pendiente: comprobar si GitHub permite, en un repositorio público personal, patrones propios de *secret scanning* con *push protection*. Pararía el NIF antes del *push*. Sin verificar.
- Comprobado el 28-12-2026: jqwik informa de los contraejemplos con `toString`. Con parámetros sueltos sí enseñaba el número generado, así que los NIF de los tests van en un tipo que los oculta.
- Pendiente: el ADR-010 tiene que avisar en la demo de no escribir datos reales en los textos libres (nombres y direcciones), que el validador de NIF no cubre. El ADR-011 tiene que elegir una licencia «sin garantía».
- Pendiente, opcional: preguntar a la AEAT si un repositorio público que no factura necesita declaración. La lectura de este ADR es nuestra, no de la AEAT.
- Pendiente: si algún día hay certificado y se sustituye el ADR-002, el productor y la empresa del titular van por variables de entorno del equipo, nunca al repositorio ni al CI.

### Confirmación

- Tests de arranque: la aplicación no arranca, y el mensaje dice qué campo falla, si falta el nombre del productor, si no hay NIF ni `IDOtro` o están los dos, si `IDOtro` es de tipo 07, si el país es `ES` con un tipo distinto de 03, o si el NIF está mal formado.
- Test del M2: el bloque `SistemaInformatico` de un registro generado valida contra el XSD y coincide con la configuración y con la versión de la build.
- Tests del validador: `89890001K` y `89890002E` pasan; `89890001Z` falla; las variantes derivadas en el test se normalizan o fallan según toque.
- Test por endpoint: solo el Administrador de la empresa cambia la razón social y el domicilio, nadie cambia el NIF, y cada cambio deja un evento de auditoría.
- Test con el perfil de la demo: crear un cliente con un NIF que no está en la lista se rechaza.
- La regla del CI tiene su test: un NIF construido al ejecutarse la hace fallar, y los de la lista no.
- El CI no encuentra, fuera de `docs/`, el título que fija el art. 15.1 de la orden para la declaración.
- Test de Playwright del M4: la página «Acerca de huella» muestra el aviso y los datos del bloque.

## Pros y contras de las opciones

### P1. Productor por configuración, sin valor por defecto

- Bien, porque nadie genera registros con el productor de ejemplo sin darse cuenta.
- Bien, porque el ejemplo de la AEAT no es un dato personal, así que puede ir en `docker-compose.yml` y el arranque sigue siendo de un comando.
- Mal, porque un `mvn spring-boot:run` sin perfil no arranca: hay que documentarlo.

### P2. El ejemplo de la AEAT por defecto en `application.yml`

- Bien, porque es lo más simple.
- Mal, porque quien despliegue huella fuera de la demo firmaría sus registros con el productor de ejemplo.

### P3. `IDOtro` con un identificador inventado

- Mal, porque con país `ES` solo vale el pasaporte (03), y un pasaporte inventado es tan arriesgado como un NIF inventado.
- Mal, porque con otro país sería decir que el productor es extranjero.

### D1. Nada

- Mal, porque la propuesta pide el aviso en el README y en la aplicación («Riesgos»).

### D2. Solo el aviso del README

- Bien, porque ya existe.
- Mal, porque quien usa la demo no lee el README.

### D3. Aviso en el README y página «Acerca de huella»

- Bien, por lo dicho en la decisión.
- Mal, porque el portfolio no enseña una declaración rellena.

### D4. Plantilla «sin firmar, no válida»

- Bien, porque enseñaría que se conoce el art. 15 de la orden.
- Mal, porque llevaría la frase de cumplimiento del art. 15.1.k, que en huella es falsa, y un hueco para el nombre, el NIF y la dirección del autor.
- Mal, porque alguien podría rellenarla y usarla. Certificar un sistema que no cumple «sería sancionable» (FAQ v1.4, nº 2).
- Mal, porque la AEAT ya publica un ejemplo con marcadores (`A999n999Z`).

### N1. Solo los NIF de ejemplo de la AEAT

- Bien, porque son los de los ejemplos oficiales, y el XML de huella se compara campo a campo con ellos.
- Bien, porque el cotejo público del QR de pruebas encuentra la factura de ejemplo de `89890001K` (M0, punto 1): están en la base de datos de pruebas de la AEAT.
- Mal, porque solo hay dos válidos, los dos con forma de DNI.
- Mal, porque la AEAT no dice en ningún sitio que sean ficticios: solo los usa en sus ejemplos. Que no sean de una persona está sin verificar.

### N2. NIF generados con el carácter de control correcto

- Bien, porque darían tantas empresas y clientes como se quisiera.
- Mal, porque cualquier DNI con la letra correcta puede ser de una persona, y cualquier NIF de sociedad, de una empresa real. Sin el censo no se puede saber, y consultarlo exige certificado o Cl@ve.
- Mal, porque no hay un rango reservado para pruebas, o al menos no lo he encontrado en ninguna fuente oficial.

### N3. Destinatarios con `IDOtro` de tipo 07

- Bien, porque la AEAT acepta el registro aunque el NIF no esté en el censo (validaciones v1.2.2, §4.3.1).
- Mal, porque el ID tiene que ser un NIF «correcto» de persona física (§4.3.1; error 1131): no evita tener un NIF.
- Mal, porque cada factura de la demo saldría «aceptada con errores» (2001).
- Mal, porque solo sirve para destinatarios (el emisor solo admite `NIF` y el productor no admite el 07), y `IDOtro` está fuera de la v1 (anexo 04-05, B.8).

### N4. Seguir la serie de la AEAT

- Mal, porque la AEAT no publica esos NIF: pueden ser otras identidades de prueba o de alguien.

### V1. Formato y carácter de control

- Bien, porque para antes de emitir lo que la AEAT rechazaría con 4116 o 1123, y la huella se calcula sobre un NIF bien escrito.
- Mal, porque el algoritmo de las sociedades no tiene fuente primaria.

### V2. Solo la longitud

- Bien, porque es lo que pide el XSD.
- Mal, porque deja pasar NIF mal escritos, que acabarían en la huella y en el QR.

### C1. Todo lo que no esté en la lista

- Bien, porque también para un número real con la letra mal.
- Mal, porque da más falsos positivos.

### C2. Solo con el carácter de control correcto

- Bien, porque da menos falsos positivos.
- Mal, porque deja pasar un DNI real con la letra mal.

### C3. Sin regla

- Mal, porque el ADR-002 ya la pide.

## Más información

- [`m1/012-datos-del-productor-y-del-emisor.md`](../m1/012-datos-del-productor-y-del-emisor.md): cada fuente, con su URL y una cita, los NIF de la AEAT página a página y las dudas abiertas.
- [`propuesta.md`](../propuesta.md): «Usuarios», «Riesgos» y «Fuera de alcance». El «Aviso» del [README](../../README.md).
- [`plan.md`](../plan.md): criterios de cierre del M1.
- Anexos del M0: [`m0/04-05-multiempresa-y-fiscal.md`](../m0/04-05-multiempresa-y-fiscal.md) (A.3, A.4.9, A.5 y B.8), [`m0/01-entorno-de-pruebas-y-normativa.md`](../m0/01-entorno-de-pruebas-y-normativa.md) (A.2) y [`m0/06-soluciones-existentes.md`](../m0/06-soluciones-existentes.md) (§2.2).
- [`m0/aeat/README.md`](../../m0/aeat/README.md): copias del XSD, de `errores.properties` y del registro de ejemplo.
- Relacionados:
  - ADR-002 (entorno de pruebas y simulador);
  - ADR-010 (despliegue de la demo);
  - ADR-011 (licencia);
  - ADR-013 (cadena por empresa, número de instalación e `IndicadorMultiplesOT`).
