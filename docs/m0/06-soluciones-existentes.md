# M0 · Punto 6 · ¿Qué existe ya?

> Anexo del M0, escrito el 14-12-2026. Lo que aquí es «la carpeta de trabajo» o `<trabajo>\…` eran las descargas de ese día, que no se conservan. Lo que hace falta para seguir está en [`m0/`](../../m0/). El resumen y las decisiones están en [`m0-validacion.md`](../m0-validacion.md).

Fecha: 14-12-2026.

**Método.** Busqué en GitHub con `gh api search/repositories` (`verifactu`, `veri-factu`, `verifactu java` y `verifactu aeat`, ordenado por estrellas) y luego saqué los metadatos, las versiones, los issues y las discusiones de cada candidato con `gh api` y GraphQL. Para los programas comerciales usé búsqueda web y abrí sus páginas de precios. No cloné ni ejecuté código de terceros: solo leí README, árboles de ficheros, algún fichero de código y los hilos.

**Leyenda.**
- **Verificado**: abrí la fuente, ya sea la API de GitHub, el hilo, el fichero o la página.
- **Según la búsqueda**: lo dice un resultado de búsqueda o una web de terceros, pero no lo comprobé en la fuente original.
- Las páginas comerciales las leí con una herramienta que resume la página. Están verificadas, pero conviene volver a mirar las cifras antes de citarlas en público.

Todas las cifras de GitHub (estrellas, fechas, issues) son del 14-12-2026.

---

## 1. Proyectos de código abierto

### Tabla resumen (los 5 elegidos)

| Proyecto | Lenguaje | Licencia | ★ | Última versión | Último commit | Qué es |
|---|---|---|---|---|---|---|
| [mdiago/VeriFactu](https://github.com/mdiago/VeriFactu) | C# (.NET) | AGPL-3.0 y licencia comercial (dual) | 341 | v1.0.68-release (26-09-2026) | 11-12-2026 | Librería, más API REST de pago y librería COM para VB6 y Access |
| [josemmo/Verifactu-PHP](https://github.com/josemmo/Verifactu-PHP) | PHP | MIT | 112 | v0.3.5 (06-12-2026) | 06-12-2026 | Librería |
| [OCA/l10n-spain › l10n_es_verifactu_oca](https://github.com/OCA/l10n-spain/tree/18.0/l10n_es_verifactu_oca) | Python (Odoo) | AGPL-3 | 635, de todo el repo `l10n-spain` | 18.0.1.5.4 y 16.0.1.3.6, según el `__manifest__` | 19-10-2026 en el módulo; el repo, 11-12-2026 | Módulo de un ERP completo |
| [invopop/gobl.es.verifactu](https://github.com/invopop/gobl.es.verifactu) | Go | AGPL-3.0 según el fichero `LICENSE`; el README dice Apache 2.0 | 15 | v0.43.0 (26-11-2026) | 26-11-2026 | Librería y CLI que convierte facturas GOBL |
| [manuel-umu/lacre](https://github.com/manuel-umu/lacre) | **Java** 25 y Spring Boot 4.1 | Apache-2.0 | 5 | v0.2.0 (release del 07-11-2026) | push del 23-11-2026 | Componente autoalojado con API REST: no es una aplicación de facturación |

Todo lo de la tabla está **verificado** con la API de GitHub. Las estrellas de OCA son las de todo el repositorio `l10n-spain`, no las del módulo.

### Qué cubre cada uno

| | Huella | XML | Validación contra XSD | Cliente SOAP | Certificado | QR | No VERI\*FACTU (firma) | Eventos | Otros |
|---|---|---|---|---|---|---|---|---|---|
| mdiago | Sí | Sí | No hay `.xsd` en el árbol. Tiene validaciones de negocio propias (`InvoiceValidation`), basadas en el documento de validaciones | Sí | Fichero `.pfx` o almacén de Windows | Sí: URL e imagen | Sí (`NoVeriFactu/Signature`) | Sí (`Business/Events`, `EventChain`) | Cola con control de flujo, consulta a la AEAT, validación de NIF con el servicio de la AEAT y reenvío con `Incidencia=S`. Guarda todo en ficheros en `C:\ProgramData\VeriFactu` |
| josemmo | Sí | Sí | No hay `.xsd` en el árbol. Valida el modelo con reglas propias | Sí, por HTTP con Guzzle | PEM o P12 | Sí (`QrGenerator`) | No lo vi en el árbol | No lo vi | El control de flujo lo deja al programa que la usa ([#52](https://github.com/josemmo/Verifactu-PHP/issues/52)) |
| OCA | Sí | Sí, con zeep a partir del WSDL | zeep solo comprueba la cardinalidad. El PR [#5143](https://github.com/OCA/l10n-spain/issues/5143), abierto, propone validar contra el XSD | Sí (zeep) | El P12 se convierte a claves PEM desde la interfaz | Sí (`verifactu_qr_url`) | No | No | Un cron cada minuto. Su README reconoce que no respeta esperas de más de 60 s. Multiempresa a través de las compañías de Odoo |
| invopop | Sí | Sí | Sí, en los tests (`test/schema/*.xsd`) | Sí | P12 | Sí | Sí: el addon cubre las dos modalidades (`signing.go`) | Sí | Un solo registro por envío (README, «Limitations») |
| lacre | Sí, con los 3 ejemplos oficiales | Sí | Sí, con los XSD oficiales y los del W3C en local | Sí: `HttpClient` del JDK, uno por obligado | P12 por obligado o un `presentador.p12` | Solo la URL de cotejo | No («queda fuera», README) | No | Outbox, despachador con `for update skip locked`, idempotencia y consola web. Detalle abajo |

Las celdas salen de los README, del árbol de ficheros y de algún fichero suelto: **verificado**. No revisé el código a fondo, así que «No lo vi» significa que no aparece en el árbol, no que esté comprobado que falta.

### Madurez

| | Tests | Versiones | Issues | Comunidad |
|---|---|---|---|---|
| mdiago | Pocos para su tamaño: unos 7 ficheros en `Tests/` frente a 507 ficheros en el repo | Versión v1.0.68 en NuGet y GitHub, con versiones frecuentes: tres en septiembre de 2026 | 1 abierta y 155 cerradas, más 115 discusiones | La más activa. El autor responde en horas y consulta a la AEAT por correo (`verifactu@correo.aeat.es`) |
| josemmo | CI y unos 16 ficheros de tests con XML de referencia (`tests/Models/Records/*.xml`) | Packagist, v0.3.x | 1 abierta y 50 cerradas, más 7 discusiones | Autor conocido: también mantiene Facturae-PHP |
| OCA | 2 ficheros de tests (`test_10n_es_verifactu.py` y `test_verifactu_invoice.py`) y runboat | Versionado de OCA por rama de Odoo (14.0 a 19.0) | Con «verifactu» en el título: 6 issues abiertas y 39 cerradas; 30 PR abiertas y 64 fusionadas | Muchas integradoras de Odoo. Es la fuente con más casos de producción y concurrencia |
| invopop | 20 ficheros `_test.go`, codecov y lint | v0.43.0, con versiones casi mensuales: v0.41, v0.42 y v0.43 entre octubre y noviembre de 2026 | 1 abierta (el aviso de awesome-spain) | Empresa (Invopop SL) que lo usa en su producto |
| lacre | 83 ficheros de test: conformidad, jqwik, XMLUnit, Testcontainers, WireMock, ArchUnit, PIT y CodeQL | v0.1.0, v0.1.1 y v0.2.0, con release-please | 0 issues y 12 PR (dependabot y release-please) | Proyecto personal. Lo creó el 03-09-2026 y lleva 83 commits |

### Otros que miré y descarté (verificado con la API)

- **[jacidProgrammer/verifactu-java](https://github.com/jacidProgrammer/verifactu-java)**: Java 21, Apache-2.0, 0 ★, 5 commits, v0.1.0-SNAPSHOT y no está en Maven Central. Librería sin framework en el núcleo y *starter* de Spring Boot 4.1. Cubre la huella con los 3 vectores, el QR con ZXing, el XML validado contra el XSD y SOAP con mTLS. Su README avisa: «*Not yet exercised against the AEAT test environment*».
- **[Opifices/Verifactu](https://github.com/Opifices/Verifactu)**: Java y Spring Boot 3.2, 4 ★ y 4 commits, todos del 14-12-2025. Sube JAR binarios al repo y el endpoint de su README (`…/VerifactuSoapV1`) no coincide con el WSDL, que dice `…/VerifactuSOAP`. **Madurez muy baja.**
- **[squareetlabs/verifactu-sdk](https://github.com/squareetlabs/verifactu-sdk)**: Java, MIT, 0 ★. No lo revisé a fondo.
- **[Eseperio/verifactu-php](https://github.com/Eseperio/verifactu-php)**: PHP, sin licencia detectada por GitHub, 52 ★, sin versiones publicadas, 7 issues abiertas y 31 cerradas. Sus issues me sirvieron (ver §2).
- **[AstroSoftwareMoon/AstroFact](https://github.com/AstroSoftwareMoon/AstroFact)**: TypeScript y Tauri, AGPL-3.0, 2 ★, creado el 22-11-2026. **Aplicación completa**: PDF y QR, las dos modalidades, modo servidor multiusuario con roles y 2FA, libros e informes, y simulador incluido. Su README no menciona multiempresa.
- **[davidcasascompetenciadigital-prog/CD-Factu](https://github.com/davidcasascompetenciadigital-prog/CD-Factu)**: Python, 12 ★, creado el 26-11-2026. Aplicación sencilla para autónomos.
- **[marcosvil01/verifactu-simulador](https://github.com/marcosvil01/verifactu-simulador)**: JavaScript, Apache-2.0, 1 ★, creado el 04-12-2026. Simulador del servicio web: valida contra el XSD, aplica reglas de negocio con los códigos de `errores.properties` e indica en qué supone el comportamiento. Interesa para el ADR-002.
- **[easybytehub/verifactu-lint](https://github.com/easybytehub/verifactu-lint)**: Python, Apache-2.0, 3 ★. Comprueba en el CI los XML generados (cadena rota, artículos de la norma).
- **[GeiserX/awesome-spain](https://github.com/GeiserX/awesome-spain)**: 376 ★. Lista de software español; casi todos los anteriores aparecen allí.
- También hay módulos de Dolibarr, Laravel, Symfony, Magento, Ruby y Rust, y **más de 400 repos** que responden a «verifactu». Muchos son de finales de 2026 y tienen README muy pulidos. He medido la madurez por los tests, las versiones y los issues, no por el README.

### lacre merece atención aparte

Es, con diferencia, lo más parecido a la parte de back-end de huella. Usa el mismo stack de la propuesta: Java 25, Spring Boot, **Spring Modulith**, PostgreSQL y Flyway, Testcontainers, **jqwik**, **WireMock** y Docker Compose. Además ya resuelve varios de los «retos técnicos» de `propuesta.md`. Esto está **verificado** en su README y en [`docs/documentacion.md`](https://github.com/manuel-umu/lacre/blob/main/docs/documentacion.md):

- Tabla `registro_facturacion` solo de inserción, con tres protecciones:
  - Un rol de la aplicación que solo tiene `SELECT` e `INSERT`. Si se conecta con un usuario que puede modificar, la aplicación no arranca.
  - Un trigger que impide `UPDATE`, `DELETE` y `TRUNCATE`.
  - `UNIQUE (obligado_id, posicion)`.
- Un cerrojo consultivo por obligado y una zona horaria por obligado (Canarias).
- Peticiones idempotentes con `Idempotency-Key`, y cerrojos pedidos siempre en el mismo orden.
- Outbox con un despachador `for update skip locked`. El turno de espera entre envíos se reserva por obligado.
- Estados del envío: PENDIENTE pasa a ACEPTADO, ACEPTADO_CON_ERRORES, RECHAZADO o DUPLICADO (código 3000).
  - lacre decide que «un rechazo se corrige con un registro nuevo, no corrigiéndolo y reenviándolo». Es una decisión suya: la AEAT también contempla el alta de subsanación con `RechazoPrevio` (ver [mdiago#151](https://github.com/mdiago/VeriFactu/issues/151) y [josemmo#80](https://github.com/josemmo/Verifactu-PHP/issues/80)).
- Tests:
  - Los 3 ejemplos oficiales y XML de referencia (`golden/*.xml`).
  - Dieciséis hilos a la vez contra PostgreSQL real.
  - WireMock para aceptado, aceptado con errores, rechazado, timeout, error HTTP y SOAP Fault.
  - [`PortalDePruebasTest`](https://github.com/manuel-umu/lacre/blob/main/src/test/java/dev/lacre/remision/internal/adaptador/PortalDePruebasTest.java), que envía de verdad al entorno de pruebas, pero solo si se activa con una variable de entorno.

**Lo que no hace lacre** (verificado en el README):
- No es un programa de facturación: recibe facturas ya numeradas de otro sistema.
- No tiene clientes, productos ni series.
- No numera ni genera el PDF.
- No tiene usuarios ni roles: una sola clave de API por despliegue y una consola para un administrador.
- No tiene interfaz para el usuario de negocio.

**Implicación para huella.** Lacre se creó el 03-09-2026, antes de la propuesta de huella (25-11-2026). Quien conozca lacre puede ver huella como derivado. Hay que nombrarlo en el README y diferenciarse por la capa de aplicación (ver §4). También conviene no leer su código en detalle antes de escribir el propio, para que el núcleo sea independiente. La licencia Apache 2.0 lo permitiría, pero se trata de que el portfolio sea creíble.

---

## 2. Problemas reales con el entorno de pruebas de la AEAT (issues y discusiones)

Todos los enlaces están **verificados**: abrí cada hilo. Entre paréntesis, la fecha del hilo.

### 2.1 Certificado y titularidad

- **No hay certificados «de prueba» oficiales públicos.** En pruebas se usa el certificado personal de la FNMT ([josemmo#51](https://github.com/josemmo/Verifactu-PHP/issues/51), 06-11-2025; [invopop, README «Limitations»](https://github.com/invopop/gobl.es.verifactu#limitations)). En el mismo hilo #51 un usuario dice que **la AEAT da certificados de pruebas para entidades desarrolladoras** si se escribe a `entidades.correo@correo.aeat.es`. **No pude confirmarlo en una fuente oficial.** En [mdiago, discusión #236](https://github.com/mdiago/VeriFactu/discussions/236) otro usuario usa «un certificado de persona jurídica emitido por el departamento de soporte de la AEAT para pruebas».
- **El NIF y el nombre del emisor tienen que coincidir con el titular del certificado.**
  - Si no coinciden: `4104 … NIF del bloque ObligadoEmision no está identificado` ([josemmo#6](https://github.com/josemmo/Verifactu-PHP/issues/6), 29-08-2025, resuelto poniendo «el NIF y el nombre correcto que aparece en el certificado»).
  - O bien `4112 El titular del certificado debe ser Obligado Emisión, Colaborador Social, Apoderado o Sucesor` ([mdiago#219](https://github.com/mdiago/VeriFactu/issues/219); [discusión #206](https://github.com/mdiago/VeriFactu/discussions/206)).
  - lacre lo documenta así: para una persona física, el nombre va como «APELLIDOS NOMBRE» ([`PortalDePruebasTest`](https://github.com/manuel-umu/lacre/blob/main/src/test/java/dev/lacre/remision/internal/adaptador/PortalDePruebasTest.java)).
- **Para enviar en nombre de otro** hacen falta los apoderamientos IZ862 e IZ863, o ser colaborador social ([Eseperio#51](https://github.com/Eseperio/verifactu-php/issues/51), 2026, todavía sin resolver en esa librería; [mdiago#169](https://github.com/mdiago/VeriFactu/issues/169)). Esto afecta a la idea de que la gestoría «solo consulta»: si algún día la gestoría enviara, necesitaría apoderamiento.
- **Un certificado no válido devuelve HTML, no SOAP**: «La respuesta recibida de la AEAT no es un XML. Es un documento html» ([mdiago, discusión #236](https://github.com/mdiago/VeriFactu/discussions/236)). Con un certificado no aceptado, `4011 Certificado no es valido` ([mdiago#139](https://github.com/mdiago/VeriFactu/issues/139)). Para comprobar el certificado basta con entrar en la sede con él ([discusión #206](https://github.com/mdiago/VeriFactu/discussions/206)).
- **Los certificados de sello van a otro host**: `prewww10` en lugar de `prewww1`. Si no, la respuesta es un 401 ([josemmo#62](https://github.com/josemmo/Verifactu-PHP/issues/62), 26-11-2025).
- **Problemas del formato del certificado** (P12/PFX):
  - En PHP: [josemmo#17](https://github.com/josemmo/Verifactu-PHP/issues/17), [#37](https://github.com/josemmo/Verifactu-PHP/issues/37) y [#87](https://github.com/josemmo/Verifactu-PHP/issues/87).
  - En .NET: [mdiago#198](https://github.com/mdiago/VeriFactu/issues/198) («the platform does not support ephemeral keys») y [discusiones #180](https://github.com/mdiago/VeriFactu/discussions/180) y [#267](https://github.com/mdiago/VeriFactu/discussions/267) («No se puede crear un canal seguro SSL/TLS» en algunos equipos).
  - En Odoo hay que convertir el P12 a PEM ([README de OCA](https://github.com/OCA/l10n-spain/tree/18.0/l10n_es_verifactu_oca)).
  - En Java, el `KeyStore` PKCS12 y `SSLContext` lo resuelven sin conversión, pero conviene un test de arranque que cargue el certificado.

### 2.2 NIF que no valida

- **La AEAT valida contra el censo también en pruebas.** Un destinatario no censado da `2001 El NIF del bloque Destinatarios no está identificado en el censo de la AEAT`.
  - La AEAT respondió por correo, y lo cita [mdiago#266](https://github.com/mdiago/VeriFactu/issues/266) (06-03-2026): si el NIF es correcto pero no está censado, se envía con `IDOtro`, con `CodigoPais=ES`, `IDType=07` («No censado») y el nombre en `NombreRazon`.
  - El registro queda **aceptado con errores (2001)**. A las 48 horas puede quedar censado, y entonces se manda un alta de subsanación con el NIF.
  - **Para el M0**: una factura de prueba a un cliente inventado saldrá como `AceptadoConErrores`, no como rechazada. Las simplificadas (F2) van sin destinatario.
- **Normalizar el NIF:**
  - Con el prefijo `ES` lo rechaza ([OCA#4623](https://github.com/OCA/l10n-spain/issues/4623)).
  - En minúsculas cambia la huella y, en esa librería, crea otra cadena ([mdiago#65](https://github.com/mdiago/VeriFactu/issues/65); la librería pasó a convertirlo a mayúsculas).
- **El servicio de validación de NIF** puede devolver el mismo NIF duplicado en la respuesta por lotes ([mdiago#165](https://github.com/mdiago/VeriFactu/issues/165)).

### 2.3 URL de los servicios

- Endpoints de pruebas: `https://prewww1.aeat.es/wlpl/TIKE-CONT/ws/SistemaFacturacion/VerifactuSOAP`, y `prewww10` con certificado de sello. Para la modalidad no VERI\*FACTU, `…/RequerimientoSOAP`.
  - **Verificado por mí**: descargué el WSDL de `prewww2` el 14-12-2026 y saqué de él las 8 `soap:address`. Coinciden con lo que cita [josemmo#20](https://github.com/josemmo/Verifactu-PHP/issues/20).
  - Producción va en `www1` o `www10.agenciatributaria.gob.es`. El host antiguo `www1.aeat.es` no responde (#20).
- **Hallazgo que corrige `fuentes.md`**: hoy el WSDL, `SuministroLR.xsd` y `errores.properties` de `prewww2.aeat.es/static_files/…/tikeV1.0/cont/ws/` **se descargan sin certificado** (HTTP 200, comprobado con curl el 14-12-2026). En `fuentes.md` pone que «piden certificado». Hay que revisarlo en el punto 2 del M0. Yo no he tocado nada de la carpeta huella.
- Para probar a mano hay herramientas web de la AEAT (enlaces según los hilos; no los abrí):
  - El cliente web del servicio: [`ClienteWSAEAT_OPC.html`](https://prewww1.aeat.es/static_files/common/internet/dep/explotacion/ws/ClienteWSAEAT_OPC.html?OPC=/static_files/common/internet/dep/aplicaciones/es/aeat/tikeV1.0/cont/ws/opciones.js) ([mdiago, discusiones #177](https://github.com/mdiago/VeriFactu/discussions/177) y [#236](https://github.com/mdiago/VeriFactu/discussions/236)) y el del portal de pruebas externas (`preportal.aeat.es`, citado en josemmo#20).
  - Una consulta web de lo enviado en pruebas: `https://prewww1.aeat.es/wlpl/TIKE-CONT/SvTikeEmitidasQuery`, que muestra la huella y la huella anterior de cada registro ([mdiago, discusión #113](https://github.com/mdiago/VeriFactu/discussions/113)).
  - Sirven para el M0 antes de escribir código.
- Antes de que se activara producción, el servicio respondía `4134 Servicio no activo` ([mdiago#41](https://github.com/mdiago/VeriFactu/issues/41)).

### 2.4 Caídas y tiempos de espera del entorno de pruebas

El entorno de pruebas **se cae con frecuencia, y producción no** a la vez:

| Fecha | Qué pasó | Fuente |
|---|---|---|
| 05-09-2025 | `env:Server Código [20009] Error interno en el Servidor`. La sede mostraba un error DB2 (`SQLCODE=-904`). Primero falló la validación del certificado | [mdiago, discusión #128](https://github.com/mdiago/VeriFactu/discussions/128) |
| 20-09-2025 | `prewww1.aeat.es` no respondía ni desde el navegador | [josemmo#14](https://github.com/josemmo/Verifactu-PHP/issues/14) |
| 10-10-2025 | HTTP 503 con cuerpo HTML | [Eseperio#30](https://github.com/Eseperio/verifactu-php/issues/30) |
| 10-10-2025, 15:30 → 11-10-2025, 11:00 | Fuera de servicio unas 20 horas | [mdiago, discusión #162](https://github.com/mdiago/VeriFactu/discussions/162) |
| 22-10-2025 | Una librería falla al parsear la respuesta («Missing `<tikR:RespuestaRegFactuSistemaFacturacion />`»). El autor lo atribuye a que preproducción «está caído, lo cual ya ha pasado varias veces» | [josemmo#38](https://github.com/josemmo/Verifactu-PHP/issues/38) |
| 25-10-2025 → 27-10-2025 | No acepta certificados de colaborador social (`4112`). Otros reciben `9001` sin XML | [mdiago, discusión #194](https://github.com/mdiago/VeriFactu/discussions/194) |
| 24-11-2025 | `env:Server Error interno en el servidor` durante unas horas | [mdiago, discusión #244](https://github.com/mdiago/VeriFactu/discussions/244) |

Otros datos sobre los tiempos:
- **Tiempo de respuesta normal**: unos 500 ms, según el autor de mdiago ([#139](https://github.com/mdiago/VeriFactu/issues/139)). Un usuario no recibía respuesta ni con 600 s de espera. Era un problema de su certificado.
- **`TiempoEsperaEnvio`**: suele ser de 60 s y hay que respetarlo salvo que se junten 1000 registros ([josemmo#52](https://github.com/josemmo/Verifactu-PHP/issues/52)). El módulo de OCA todavía no respeta esperas de más de 60 s (su README, «Known issues»).

**Conclusión para el ADR-002**: el simulador no es solo un plan B. Hace falta igualmente para el CI, porque el entorno real no es fiable como dependencia de los tests. El envío real conviene hacerlo con un test que solo se active a mano, como el `PortalDePruebasTest` de lacre.

### 2.5 Duplicados, reintentos e incidencias

- **Duplicado**: `3000 Registro de facturación duplicado` ([mdiago#23](https://github.com/mdiago/VeriFactu/issues/23), con el ejemplo de reenvío). lacre lo trata como un estado final, DUPLICADO. Hay que tratarlo como éxito, como dice la propuesta.
- **Los errores de cabecera devuelven un SOAP Fault de todo el envío**, no una respuesta por registro. Ejemplo: `faultcode env:Client`, `Codigo[4104]` ([mdiago#101](https://github.com/mdiago/VeriFactu/issues/101)). Esa librería no avisaba al programa en ese caso. Hay que distinguir tres resultados: un Fault, una respuesta con estados por registro y una respuesta en HTML.
- **Reintento tras un corte de red**:
  - Hay que reenviar el mismo registro con `Incidencia=S` en la cabecera ([mdiago#112](https://github.com/mdiago/VeriFactu/issues/112)).
  - Según una respuesta de la AEAT citada en [mdiago, discusión #276](https://github.com/mdiago/VeriFactu/discussions/276), así se evita el error `2004` por el tiempo pasado desde que se generó el registro.
  - En el caso de las simplificadas, el reenvío fallaba porque la librería ponía un destinatario donde no hacía falta (#112).
- **Subsanar un rechazo** (mdiago y josemmo):
  - La subsanación falla cuando el rechazo llega después de un reintento por caída de red ([mdiago#151](https://github.com/mdiago/VeriFactu/issues/151)).
  - En el alta por rechazo previo, si se informa mal `RechazoPrevio`, la AEAT responde `3002 No existe el registro de facturación` ([josemmo#80](https://github.com/josemmo/Verifactu-PHP/issues/80)).
  - En OCA, el alta por rechazo se enviaba como un alta normal ([OCA#4420](https://github.com/OCA/l10n-spain/issues/4420)).
- **La AEAT no comprueba el sentido de una subsanación**: aceptó una que cambiaba el NIF del cliente ([mdiago, discusión #87](https://github.com/mdiago/VeriFactu/discussions/87)). La regla de cuándo se subsana y cuándo se rectifica la tiene que imponer el programa.
- **Problemas de los SIF en producción**, todos de OCA:
  - Bucle infinito de reintentos que llena la base de datos con respuestas guardadas: «gigas» en instancias contra el entorno de pruebas ([OCA#4810](https://github.com/OCA/l10n-spain/issues/4810)).
  - Un registro defectuoso bloquea el lote entero y se etiqueta como «error de conexión» ([OCA#5142](https://github.com/OCA/l10n-spain/issues/5142)).
  - Al cambiar la gestión de excepciones se perdió la causa del error ([OCA#4952](https://github.com/OCA/l10n-spain/issues/4952)).
  - Contención de cerrojos (`55P03`, `40001`) en el cron de envío ([OCA#5102](https://github.com/OCA/l10n-spain/issues/5102)).

### 2.6 Encadenamiento, «primer registro» y reloj

- **`2007 No debe informarse como primer registro…`** llega si se reinicia la cadena y ya hay registros de ese emisor y ese sistema informático. Es un error admisible: el registro queda aceptado con errores ([discusión #156](https://github.com/mdiago/VeriFactu/discussions/156), [mdiago#223](https://github.com/mdiago/VeriFactu/issues/223) y [#65](https://github.com/mdiago/VeriFactu/issues/65)).
  - Según el autor de mdiago, la AEAT identifica la cadena por el NIF, el `SistemaInformatico` y el `NumeroInstalacion`. Con un `NumeroInstalacion` nuevo se empieza otra cadena sin el 2007 ([discusión #113](https://github.com/mdiago/VeriFactu/discussions/113)).
  - lacre avisa: «a partir del segundo envío es normal recibir el error admisible 2007» en sus pruebas manuales.
  - **Para huella**: en el entorno de pruebas, cada base de datos nueva (cada `docker compose up` desde cero) debería usar su propio `NumeroInstalacion`, o los tests tendrán que aceptar el 2007.
- **¿La AEAT comprueba la cadena?** En marzo de 2025 un usuario dijo que no comprueba el encadenamiento con el registro anterior: se puede mandar una huella anterior falsa ([mdiago#36](https://github.com/mdiago/VeriFactu/issues/36)). Pero `errores.properties` (**verificado**, descargado el 14-12-2026) recoge como **errores admisibles**, es decir, aceptado con errores:
  - `2000 El cálculo de la huella suministrada es incorrecta`;
  - `2002` y `2003`: longitud y contenido de la huella anterior;
  - `2007`;
  - `2008`: la huella anterior es igual a la actual.

  En resumen, recalcula la huella y avisa, pero **no rechaza**. Esto sirve en el M0: si el entorno de pruebas no devuelve `2000`, mi huella está bien. Si una huella mala no da rechazo, los tests tienen que buscar el código 2000 en las respuestas.
- **Reloj**: `2004 El valor del campo FechaHoraHusoGenRegistro debe ser la fecha actual del sistema de la AEAT, admitiéndose un margen de error de: 240 segundos` ([mdiago#152](https://github.com/mdiago/VeriFactu/issues/152)). La causa era un servidor con el reloj adelantado. También sale si se para el programa en un punto de interrupción más de 4 minutos. Va aparte del minuto del art. 7.i que cita la propuesta. Merece un test con `Clock` fijo y una alerta de desfase NTP.
- **El tipo de factura se recalculaba al enviar** y podía no coincidir con el de la huella ([OCA#5279](https://github.com/OCA/l10n-spain/issues/5279)). Los campos de la huella hay que fijarlos una vez y enviar ese mismo dato.
- **Formato de la fecha en la huella**: `dd-mm-aaaa`, no ISO. Una librería se equivocó ([Eseperio#52](https://github.com/Eseperio/verifactu-php/issues/52)).

### 2.7 Diferencias entre la documentación y el comportamiento real

- **Errata en el documento de validaciones** (la tolerancia de la cuota repercutida, apartado 15.7). La AEAT la reconoció por correo y unificó la validación ([mdiago#31](https://github.com/mdiago/VeriFactu/issues/31), 24-02-2025).
- **Validaciones de la librería más estrictas que la AEAT**: probaron 8360 registros y encontraron reglas que rechazan lo que la AEAT acepta, por ejemplo la clave 07 con S1, o una fecha de operación del año siguiente ([mdiago#303](https://github.com/mdiago/VeriFactu/issues/303), 26-10-2026). Si huella valida antes de enviar, cada regla debe citar su apartado y probarse contra el documento.
- **Fecha de expedición mínima**: el 28-10-2024. La AEAT lo rechaza ([josemmo#16](https://github.com/josemmo/Verifactu-PHP/issues/16); [discusión #229](https://github.com/mdiago/VeriFactu/discussions/229)).
- **`DetalleDesglose`: máximo 12**. El desglose es por tipo de IVA, no por línea de factura ([mdiago#105](https://github.com/mdiago/VeriFactu/issues/105)).
- **Cardinalidad y facetas del XSD**: zeep deja pasar un `NombreRazon` de 130 caracteres (el máximo es 120), un `NIF` de 8, un `TipoImpositivo` con 3 decimales… Validar contra el XSD local los detecta ([OCA#5143](https://github.com/OCA/l10n-spain/issues/5143)). En Java, JAXB tampoco valida facetas si no se le pasa un `Schema`.
- **Esquema `xmldsig` remoto**:
  - `SuministroInformacion.xsd` importa `xmldsig-core-schema.xsd` desde w3.org. Desde que w3.org pasó a Cloudflare puede devolver un 403 con un desafío JavaScript ([OCA#4951](https://github.com/OCA/l10n-spain/issues/4951)).
  - Con el parche de seguridad de PHP de noviembre de 2026, el DOCTYPE de ese esquema rompe SoapClient ([Eseperio#57](https://github.com/Eseperio/verifactu-php/issues/57)).
  - **Hay que guardar los XSD, también el del W3C, en el repositorio y resolverlos con un catálogo**, como hace lacre (`src/main/resources/xsd/w3c/`).
- **Una factura con un solo impuesto no sujeto** deja `DetalleDesglose` vacío y rompe el envío entero ([OCA#5143](https://github.com/OCA/l10n-spain/issues/5143)).
- **Redondeo**: 134,50 × 21 % = 28,245. Por coma flotante salía 28,2449…, y la librería esperaba 28,24 ([josemmo#88](https://github.com/josemmo/Verifactu-PHP/issues/88)). Refuerza `BigDecimal` y una única función de formato.
- **`errores.properties` está en ISO-8859-1**, no en UTF-8 (**verificado**: lo descargué y lo pasé por `file` e `iconv`). Si se carga como catálogo de errores, hay que leerlo con esa codificación.

### 2.8 Numeración y concurrencia (en programas reales)

- **Publicar la factura y crear su eslabón no era atómico con concurrencia**. La solución propuesta: bloquear las filas de la cadena con `FOR UPDATE NOWAIT` en orden determinista **antes** de numerar, y dejar que la transacción entera se reintente ([OCA#5158](https://github.com/OCA/l10n-spain/issues/5158), PR abierto, con un test real de dos transacciones).
- **La interfaz de Odoo permite dejar la numeración en un estado inconsistente**: borradores que reservan número o una factura borrada antes de activar VERI\*FACTU ([OCA#5170](https://github.com/OCA/l10n-spain/issues/5170), abierto).
- **Una oficina con varios puntos de venta y cadenas separadas**: según las FAQ, es posible si cada uno es un SIF con su propia instalación ([mdiago#36](https://github.com/mdiago/VeriFactu/issues/36)).
- **Borradores**: varios integradores coinciden en crear borradores sin número y numerar al emitir, que es cuando se envía ([josemmo#48](https://github.com/josemmo/Verifactu-PHP/issues/48); [Eseperio#43](https://github.com/Eseperio/verifactu-php/issues/43)).

### 2.9 Catálogo de errores (verificado)

Descargué [`errores.properties`](https://prewww2.aeat.es/static_files/common/internet/dep/aplicaciones/es/aeat/tikeV1.0/cont/ws/errores.properties) el 14-12-2026 sin certificado. Tiene 252 líneas y tres bloques:
- **«Rechazo del envío completo»**: 40 códigos `4xxx`. Por ejemplo, 4102 (no cumple el esquema), 4104, 4112, 4113 y 4114 (límites), 4119 (codificación no UTF-8), 4134 (servicio no activo), 4138 (petición vacía o codificación incorrecta) y 4139 (servicio no habilitado en producción).
- **«Rechazo de la factura (o de la petición completa si el error se produce en la cabecera)»**: 188 códigos `1xxx` y 9 `3xxx`. Por ejemplo, 1100, 1110 (NIF no censado), 3000 (duplicado), 3001 (ya dado de baja), 3002 (no existe) y 3003 (el presentador no tiene permisos).
- **«Aceptación del registro (posteriormente deben ser subsanados)»**: 10 códigos `2xxx`, del 2000 al 2009 (huella, NIF del destinatario, huella anterior, reloj, totales, primer registro e IPSI).

Esa división corresponde a tres caminos en el código: un Fault o un rechazo global, un rechazo del registro y un registro aceptado con errores.

---

## 3. Programas comerciales

| | Cómo presenta VERI\*FACTU | Multiempresa | Roles | Acceso de gestoría | Precio de entrada (público) |
|---|---|---|---|---|---|
| **[Holded](https://www.holded.com/es/precios)** | «Todos los planes incluyen Verifactu». En su [página VERI\*FACTU](https://holded.com/verifactu-invoicing-software): envío automático y QR, **borradores** que se revisan antes del registro definitivo, se presenta como «colaborador social» de la AEAT y promete una «audit trail» inalterable. No dice qué modalidad usa ni qué pasa si la AEAT no responde | Grupos de empresas con cuenta de resultados consolidada desde el plan Advanced. En [asesorías](https://www.holded.com/es/asesorias): «toda tu cartera desde una sola cuenta» | Roles estándar (Standard) y permisos a medida (Advanced). De 2 a 15 usuarios, y cada extra cuesta 12 €/mes | «Todos los planes incluyen acceso para tu asesoría partner», que no ocupa plaza de usuario | Basic: **34 €/mes** (17 €/mes los 3 primeros meses), sin IVA, con 2 usuarios |
| **[Quipu](https://getquipu.com/es/plan-de-precios)** (TeamSystem) | «Adaptado a Verifactu» en cada plan, y una fila «Operativa VeriFactu» en la tabla | No se menciona | Hay una fila «Roles del usuario personalizados», pero no se ve en qué planes. Usuarios: 1, 1 y 3, y cada extra cuesta 5 €/mes | Para despachos, «propuesta personalizada». Servicio de gestoría opcional desde 80 € | Starter: **8,5 €/mes** con un 50 % de descuento (17 € tachado), o 168 €/año. No dice si incluye IVA |
| **[Contasimple](https://www.contasimple.com/precios)** | Una solución «Verifactu gratis AEAT». La página de precios no dice qué planes lo incluyen | No se menciona en la página de precios. *Según la búsqueda* ([guiadesoftware](https://www.guiadesoftware.com/software/contasimple)) hay un plan Premium con multiempresa y acceso para el asesor, pero no coincide con los planes publicados | No se describen. «Multiusuario (1 usuario incluido)» | Exportación «para tu gestor» (a3ASESOR) y una sección «Conecta tu asesoría» | Básico **gratis**. Profesional, 12,95 o 10,95 €/mes según la forma de pago, sin IVA |
| **[Aplicación gratuita de la AEAT](https://sede.agenciatributaria.gob.es/Sede/ayuda/consultas-informaticas/presentacion-declaraciones-ayuda-tecnica/aplicacion-gratuita-verifactu-aeat.html)** (referencia) | Genera la factura y envía el registro. Pensada para «baja facturación» | No | — | Solo emisión en nombre propio o por un apoderado (IZ862 e IZ863) | Gratis. No admite simplificadas, ni las claves de régimen 03, 05, 06 y 09, ni varios destinatarios. «No es posible exportar registros» (página actualizada el 01-12-2026) |

Todo verificado en las páginas enlazadas el 14-12-2026, salvo lo marcado «según la búsqueda». Las cifras cambian con las promociones (Holded y Quipu anuncian un 50 % durante 3 meses, y Contasimple un código BLACK2026).

**Lo que tienen en común**: todos venden «VERI\*FACTU incluido» como algo que no se ve. Ninguno enseña al usuario el estado de cada envío, la cadena ni qué pasa si la AEAT no responde. Que la gestoría entre sin ocupar plaza es un argumento de venta: Holded lo tiene en todos los planes. La multiempresa aparece en los planes caros o para asesorías.

---

## 4. Conclusión

### Qué está resuelto en el ecosistema

- **El núcleo VERI\*FACTU está resuelto en abierto, en casi todos los lenguajes y también en Java.**
  - Huella con los vectores oficiales, XML validado contra el XSD, cliente SOAP con certificado, QR y control de flujo.
  - La modalidad no VERI\*FACTU y los eventos, en mdiago e invopop.
  - Simuladores y linters.
- **Incluso los retos 2 y 3 de la propuesta ya están resueltos en abierto, con el mismo stack**: la cadena que no se puede romper y el diálogo con la AEAT con outbox, control de flujo, estados y duplicados. Lo hace lacre, con Spring Modulith, PostgreSQL de solo inserción con tres protecciones, cerrojos consultivos, WireMock, jqwik y PIT.
- **Lo que no he visto en abierto**: una **aplicación de facturación multiempresa** con:
  - aislamiento entre empresas;
  - usuarios con un rol en cada empresa, incluida una gestoría de solo lectura;
  - numeración sin huecos probada con concurrencia;
  - PDF con QR, libro de facturas y auditoría de usuarios.
  - Odoo y OCA lo hacen dentro de un ERP enorme, y sus issues muestran que la numeración y la concurrencia siguen dando guerra (OCA#5158 y #5170). AstroFact tiene roles, pero no menciona multiempresa. lacre no tiene usuarios.

### Ideas que conviene adoptar

1. **Vectores de prueba**:
   - Los 3 ejemplos oficiales.
   - XML de referencia comparados con XMLUnit (lacre `golden/`, josemmo `tests/…/*.xml`).
   - Tests de propiedades sobre la cadena.
   - En el entorno de pruebas, comprobar que no aparece el `2000`: es el oráculo de la AEAT para la huella.
2. **XSD en el repositorio**, también `xmldsig-core-schema.xsd` del W3C, con un catálogo y validación **antes** de enviar (OCA#5143, #4951; Eseperio#57).
3. **Catálogo de errores** cargado de `errores.properties` (en ISO-8859-1), con tres caminos: Fault o rechazo global (`4xxx`), rechazo del registro (`1xxx`/`3xxx`) y aceptado con errores (`2xxx`). El `3000` es éxito. Una respuesta HTML es un error de transporte o de certificado.
4. **Aislar cada registro del lote**: un registro defectuoso no bloquea a los demás (OCA#5142). También:
   - un límite de reintentos;
   - no guardar una respuesta idéntica cada minuto (OCA#4810);
   - guardar siempre el texto del error (OCA#4952);
   - `Incidencia=S` en los reenvíos con retraso.
5. **Los datos de la huella se fijan una vez y se envían tal cual** (OCA#5279), con un único formateador de fechas e importes para el XML y la huella (`FormatosAeat` en lacre; Eseperio#52).
6. **Normalizar el NIF**: mayúsculas y sin el prefijo `ES` (mdiago#65, OCA#4623). Para clientes no censados, `IDOtro` con tipo 07 (mdiago#266).
7. **Reloj**: `Clock` inyectado y tests del margen de 240 s (`2004`).
8. **`NumeroInstalacion` distinto por entorno** para no chocar con el `2007` en el entorno de pruebas compartido.
9. **El envío real va en un test aparte que solo se activa a mano**, como el `PortalDePruebasTest` de lacre. El CI usa el simulador o WireMock. La tabla de reglas del README de `verifactu-simulador` sirve de lista de comprobación para el simulador propio.
10. **Borradores sin número hasta emitir** (Holded y josemmo#48): encaja con la numeración sin huecos.

### Para el M0, el punto 1 y la propuesta

- Probar primero con las herramientas web de la AEAT (el cliente del servicio web y la consulta de emitidas), con el certificado de la FNMT y **el NIF y el nombre exactos del certificado**.
- Para no usar el certificado personal hay una vía, según un comentario de un issue: pedir un certificado de pruebas a `entidades.correo@correo.aeat.es`. No está confirmada en una fuente oficial.
- Un cliente inventado dará `2001` (aceptado con errores), no un rechazo. **Corregido en el resumen del M0:** eso solo pasa si se envía en `IDOtro` con `IDType 07`. Enviado como `<NIF>`, el registro se rechaza con el `1193` (validaciones v1.2.2, §3.1.3 y §4.3.1).
- En `fuentes.md` hay que corregir que los XSD y el WSDL «piden certificado»: hoy se descargan sin él.
- Contar con caídas de horas o de un día del entorno de pruebas.

### Texto propuesto para el README (4 frases)

> huella no es una librería de VERI\*FACTU: de eso ya hay buenas opciones abiertas, como [VeriFactu](https://github.com/mdiago/VeriFactu) para .NET, [Verifactu-PHP](https://github.com/josemmo/Verifactu-PHP), [gobl.es.verifactu](https://github.com/invopop/gobl.es.verifactu) en Go o [lacre](https://github.com/manuel-umu/lacre) en Java. De ellas he tomado ideas como probar con los ejemplos oficiales y validar contra los XSD. Es una aplicación de facturación completa y multiempresa, con clientes, productos, series con numeración sin huecos, facturas en PDF con su QR y usuarios con un rol en cada empresa, incluida una gestoría que solo consulta. Los registros encadenados y su envío al entorno de pruebas de la AEAT forman parte del ciclo de vida de cada factura, y hay tests que lo demuestran. Es un proyecto de portfolio: no sirve para facturar de verdad ni compite con Holded, Quipu o la aplicación gratuita de la AEAT.

### Resultado para la tabla del M0 (sugerencia)

| 6 | Soluciones existentes | Hecho: 5 proyectos abiertos, 3 programas comerciales y la aplicación gratuita de la AEAT | 14-12-2026 | El núcleo VERI\*FACTU está resuelto en abierto, también en Java (lacre, con el mismo stack). huella se diferencia por ser una aplicación multiempresa con roles. Issues útiles para el entorno de pruebas: ver las notas del punto 6 |
