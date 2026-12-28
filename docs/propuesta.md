# Propuesta

Fecha: 25-11-2026. Revisada el 14-12-2026 con los resultados del M0 y el 28-12-2026 con el [recorte de la 1.0.0](m1/recorte-v1.md): el envío y la subsanación pasan a la 1.1.0.

## Problema

La ley antifraude (Ley 11/2021) obliga a que los programas de facturación garanticen que nadie altera las facturas después de expedirlas. Lo desarrollan el Real Decreto 1007/2023 y la Orden HAC/1177/2024. Todo programa de facturación tiene que:

- Generar un **registro de facturación** inalterable por cada factura (de alta) y por cada anulación.
- **Encadenar** cada registro con el anterior mediante una huella SHA-256.
- Imprimir en la factura un **código QR** con el que el cliente puede cotejarla en la sede de la AEAT.
- En la modalidad VERI\*FACTU, **enviar** cada registro a la AEAT por un servicio web.

El Real Decreto-ley 43/2026, en vigor desde el 26-11-2026, deja una sola fecha para todos: según la AEAT, **antes del 6-10-2028**, a la vez que la factura electrónica entre empresas. Sustituye a las fechas de 2027 del Real Decreto-ley 15/2025, pero el 14-12-2026 aún no estaba convalidado (ver [`fuentes.md`](fuentes.md)).

Este proyecto no busca competir con los programas comerciales. Es un proyecto de portfolio con forma de aplicación de empresa. Este dominio obliga a resolver los problemas de un sistema de gestión:

- ¿Cómo garantizas que no haya huecos en la numeración con muchas peticiones a la vez?
- ¿Qué pasa si la AEAT no responde o rechaza la mitad de un envío?
- ¿Cómo demuestras que nadie ha tocado una factura?
- ¿Cómo evitas que una empresa vea los datos de otra?

## Qué existe ya

El núcleo de VERI\*FACTU está resuelto en abierto: [VeriFactu](https://github.com/mdiago/VeriFactu) en .NET, [Verifactu-PHP](https://github.com/josemmo/Verifactu-PHP), [gobl.es.verifactu](https://github.com/invopop/gobl.es.verifactu) en Go, el módulo de Odoo de la OCA y [lacre](https://github.com/manuel-umu/lacre) en Java. lacre usa casi el mismo stack que propongo y ya resuelve la cadena y el envío, pero es un componente: no tiene usuarios ni roles, no numera y no genera el PDF.

huella no es otra librería. Es una aplicación de facturación multiempresa:

- clientes, productos y series con numeración sin huecos;
- facturas en PDF con su QR;
- usuarios con un rol en cada empresa, incluida una gestoría que solo consulta;
- auditoría.

Los registros encadenados y su envío forman parte del ciclo de vida de cada factura. El detalle está en [`m0/06-soluciones-existentes.md`](m0/06-soluciones-existentes.md).

## Usuarios

Cada usuario tiene un rol en cada empresa a la que pertenece.

| Rol | Qué hace |
|---|---|
| Administrador de la empresa | Da de alta a los usuarios, los datos fiscales y las series de facturación |
| Facturación | Crea clientes y productos; emite, rectifica y anula facturas |
| Consulta (por ejemplo, la gestoría) | Ve las facturas, el libro de facturas emitidas, el estado de los envíos y la auditoría, y exporta datos. No puede emitir nada |

## Funciones

**Primera versión:**

- Varias empresas aisladas en la misma instalación.
- Clientes, productos y servicios, y series de facturación.
- Facturas completas (F1), simplificadas (F2) y rectificativas por diferencias (R1, R4 y R5), con varios tipos de IVA por factura (21, 10 y 4 %) y retención de IRPF del 15 o el 7 %. El detalle está en el punto 5 de [`m0-validacion.md`](m0-validacion.md).
- Numeración correlativa sin huecos por serie.
- Un registro de alta por cada factura y uno de anulación por cada anulación, con su huella encadenada en una cadena por empresa. Antes de generar cada registro se comprueba el anterior. En modo VERI\*FACTU es voluntario (art. 3 de la orden), pero se hace igual.
- La empresa activa, siempre visible, y un aviso de que la instalación lleva varias empresas (art. 2.d de la orden).
- PDF de la factura con el código QR y la marca «Demostración. Sin validez fiscal». Sin envío no puede llevar la leyenda de factura verificable.
- *(1.1.0)* Envío de los registros a un simulador del servicio de la AEAT, construido a partir de su documentación, con control de flujo y tratamiento de cada respuesta. Sin certificado no se envía al entorno real ([ADR-002](adr/002-entorno-de-pruebas-y-simulador.md)).
- Libro de facturas emitidas, exportable a CSV.
- Registro de auditoría de cada acción de los usuarios.

**Después:**

- Versión 1.1.0: envío y subsanación de los registros.
- Panel con lo facturado por mes y el IVA repercutido por trimestre.
- Facturas recurrentes y envío de la factura por email.
- Consulta de los registros enviados a la AEAT (servicio de consulta).
- Modalidad no VERI\*FACTU: firma electrónica de los registros y registro de eventos.
- Interfaz en inglés.

## Retos técnicos

1. **Numeración sin huecos con concurrencia.**
   - Las secuencias de PostgreSQL dejan huecos cuando se deshace una transacción, así que no sirven.
   - Propuesta: un contador por serie con bloqueo de fila, en la misma transacción que la factura.
   - Se mide con un test de muchos hilos emitiendo en la misma serie.
2. **Una cadena de registros que no se puede romper.**
   - Cada empresa tiene una sola cadena, que comparten todas sus series (arts. 2.b y 7.c de la orden). Cada registro lleva la huella del anterior, así que dentro de una empresa los registros se generan de uno en uno, aunque sean de series distintas. Empresas distintas van en paralelo. Hay que medir cuánto limita eso.
   - Antes de generar un registro, el sistema comprueba que el último está bien encadenado y que su fecha no es más de un minuto posterior a la hora actual (art. 7.i de la orden). En modo VERI\*FACTU no es obligatorio (art. 3), pero la AEAT no rechaza una cadena rota, solo avisa, así que el control es nuestro. Esto obliga a pensar en los relojes.
   - Los registros solo se añaden. Lo impone la base de datos: el usuario de la aplicación no puede modificarlos ni borrarlos.
   - La huella se comprueba con los tres ejemplos oficiales del documento de la AEAT y con su registro de ejemplo. En el M0 ya salen con un script ([`../m0/huellas.mjs`](../m0/huellas.mjs)).
   - Un verificador recorre la cadena entera. Un test de propiedades altera cualquier campo de cualquier registro y comprueba que lo detecta.
3. **Hablar con un servicio externo estricto.**
   - El servicio de la AEAT es SOAP 1.1 por HTTPS con certificado electrónico cualificado. El cliente se genera a partir del WSDL y se prueba contra el simulador.
   - Patrón outbox: la factura y su envío pendiente se guardan en la misma transacción, y un proceso aparte envía por lotes.
   - Control de flujo: entre envíos hay que esperar el `TiempoEsperaEnvio` que devuelve la AEAT (60 s al principio), salvo que se junten antes 1000 registros.
   - Cada envío tiene un estado global (`Correcto`, `ParcialmenteCorrecto`, `Incorrecto`) y cada registro el suyo (`Correcto`, `AceptadoConErrores`, `Incorrecto`).
     - Un registro rechazado no queda guardado en la AEAT: se corrige y se vuelve a enviar.
     - Uno aceptado con errores sí queda guardado y hay que subsanarlo.
     - Los dos casos necesitan su propio estado.
   - Cada envío es de una sola empresa, así que los lotes van por empresa.
   - Un reintento de algo que ya llegó lo rechaza la AEAT como duplicado (3000), con el estado del registro que ya tenía. Hay que tratarlo como éxito, no como error.
   - Un simulador de la AEAT permite forzar caídas, tiempos agotados y rechazos parciales. No se envía nada a la AEAT real ([ADR-002](adr/002-entorno-de-pruebas-y-simulador.md)), así que el simulador tiene que ser fiel: valida contra los XSD, usa los códigos de `errores.properties` y cada regla cita su fuente.
4. **Varias empresas sin fugas de datos.** Cada consulta se filtra por empresa, en la aplicación o con Row-Level Security de PostgreSQL (ADR). Hay tests que intentan leer y modificar datos de otra empresa por cada endpoint.
5. **Dinero sin errores.** Decimales exactos (`BigDecimal`), una regla de redondeo documentada y el mismo formato de los importes en el XML y en la huella.

## Stack propuesto

Es provisional: cada elección se confirma con su ADR (ver [`plan.md`](plan.md)). El [ADR-001](adr/001-arquitectura-y-stack.md) lo contrastó el 14-12-2026 con 20 ofertas de desarrollo. El núcleo (Java, Spring Boot, SQL, REST y Git) se confirma. Keycloak (0 ofertas) queda solo para autenticar, y los roles por empresa van en la base de datos. Que Angular «lo piden las consultoras» no se confirma. Se añade el despliegue de la demo en la nube.

| Pieza | Propuesta | Por qué | Alternativas a evaluar |
|---|---|---|---|
| Arquitectura | Monolito modular (Spring Modulith) | Un solo despliegue con módulos de límites claros. Microservicios no aportan nada a este tamaño | Servicios separados |
| Back-end | Java 25 (LTS) y Spring Boot | Es lo que más se pide para software de gestión | Kotlin, .NET |
| API | REST con OpenAPI | Contrato para el front-end y para los tests | GraphQL |
| Base de datos | PostgreSQL y Flyway | Transacciones, bloqueo de fila, Row-Level Security y migraciones versionadas | MariaDB |
| Acceso a datos | jOOQ o Spring Data JPA | SQL explícito para los bloqueos, o lo más habitual en empresa | — |
| Autenticación | Spring Security, con los usuarios en la base de datos ([ADR-014](adr/014-inicio-de-sesion-con-spring-security.md)) | Un contenedor menos que mantener | Keycloak |
| SOAP | Cliente generado desde el WSDL | El servicio de la AEAT es SOAP 1.1 | Spring Web Services o Apache CXF |
| PDF y QR | Apache PDFBox u OpenPDF, y ZXing | Libres | — |
| Front-end | Angular | Ya lo he usado y lo piden las consultoras | React |
| Tests | JUnit 5, Testcontainers, WireMock, jqwik y Playwright | Base de datos real en los tests, AEAT simulada, tests de propiedades y de extremo a extremo | — |
| Local | Docker Compose: aplicación y PostgreSQL | Todo arranca con un comando | — |
| CI/CD | GitHub Actions e imagen en GitHub Container Registry | Ya lo he usado | — |
| Observabilidad | Actuator, Micrometer y logs en JSON | Métricas de los envíos y de la latencia | OpenTelemetry |

## Riesgos

| Riesgo | Qué hacer |
|---|---|
| Sin certificado no hay prueba de que la AEAT acepte los registros (decidido el 14-12-2026) | Todo va al simulador ([ADR-002](adr/002-entorno-de-pruebas-y-simulador.md)). Lo compensan los vectores oficiales de la huella, los XSD, los ejemplos de petición de la AEAT y el cotejo público del QR. El README lo dirá así. Si algún día hay certificado, el guion está preparado |
| Datos personales en el repositorio o en la demo | Como no se envía nada a la AEAT, todos los NIF (productor, emisores y clientes) son los de ejemplo de la AEAT o inventados. El CI busca NIF reales, certificados y URL de la AEAT |
| Ya existe un proyecto parecido en Java ([lacre](https://github.com/manuel-umu/lacre)) | Citarlo en el README y diferenciarse en la aplicación: usuarios y roles por empresa, numeración, PDF y auditoría. No leer su código antes de escribir el propio |
| Las especificaciones cambian de versión | Anotar la versión de cada documento en [`fuentes.md`](fuentes.md) y validar el XML contra los XSD en el CI |
| Alguien lo usa para facturar de verdad | Aviso en el README y en la aplicación. La configuración no admite ninguna URL de la AEAT |
| La normativa fiscal es enorme | Solo el régimen general del IVA. Lo demás queda fuera de alcance |
| El aplazamiento a 2028 (ya publicado, RDL 43/2026) le quita actualidad | El valor para el portfolio no depende de la fecha: el dominio y los problemas son los mismos |
| El proyecto crece y no llego a la demo | La demo es parte del M4, pero desde el M1 cada hito deja algo que se puede probar con `docker compose up` |

## Fuera de alcance

- El uso real o comercial y la declaración responsable.
- La modalidad no VERI\*FACTU en la primera versión.
- IGIC, IPSI, regímenes especiales del IVA (recargo de equivalencia, criterio de caja…), operaciones intracomunitarias y exportaciones.
- Operaciones exentas o no sujetas, inversión del sujeto pasivo, facturas en sustitución de simplificadas (F3), rectificativas por concurso o incobrables (R2 y R3), rectificación por sustitución, destinatarios extranjeros y facturas con varios destinatarios.
- La factura electrónica entre empresas (Facturae y la ley Crea y Crece).
- Facturas recibidas, contabilidad, cobros y presupuestos.

## Objetivos del proyecto

- Demostrar que sé leer una normativa técnica y aplicarla, con referencias a los artículos.
- Trabajar en el repositorio como en un equipo: issues, pull requests, CI obligatorio y versiones publicadas.
- Una demo que cualquiera pueda probar en un minuto, sin instalar nada.
- Un artículo técnico, por ejemplo «Facturas sin huecos: numeración correlativa con concurrencia en PostgreSQL».
