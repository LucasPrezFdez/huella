# Plan

Fecha: 25-11-2026. Revisado el 14-12-2026 con los resultados del M0. Las cifras marcadas como *(provisional)* se fijan al cerrar el M0.

## Forma de trabajar

Desde el M1, el repositorio funciona como si fuéramos un equipo:

- Un issue por tarea, en GitHub Projects, con un milestone por hito.
- Una rama y un pull request por issue. `main` está protegida y no se fusiona nada sin el CI en verde.
- Conventional Commits, versiones con etiquetas semver y CHANGELOG generado (release-please).
- Cada decisión no trivial tiene su ADR en `docs/adr/`, en formato MADR 4.0.
- Dependabot y escaneo de código con CodeQL.

## M0 · Validación

Comprobar que el proyecto se puede hacer antes de escribir código. Lista completa en [`m0-validacion.md`](m0-validacion.md).

**Entregables:**

- Acceso al entorno de pruebas de la AEAT comprobado, o descartado con su motivo.
- Los documentos técnicos de la AEAT, con su versión anotada.
- La huella de los tres ejemplos oficiales calculada a mano.
- El subconjunto fiscal de la primera versión.
- El stack confirmado con una muestra de lo que piden las empresas.

**Criterio de cierre:** la tabla de resultados de `m0-validacion.md` está completa y están tomadas las decisiones del ADR-001 y el ADR-002.

## M1 · Núcleo de facturación

**Entregables:**

- Proyecto Spring Boot con sus módulos, Flyway y Docker Compose (aplicación y PostgreSQL).
- Empresas, usuarios con rol por empresa, clientes, productos, series y facturas del subconjunto fiscal del M0 (punto 5): F1, F2, y R1, R4 y R5 por diferencias.
- La empresa activa, siempre visible, y el aviso de que la instalación lleva varias empresas (art. 2.d de la orden).
- Cálculo de bases, cuotas de IVA, retenciones y totales, con un catálogo de tipos de IVA con fechas de vigencia.
- Numeración correlativa por serie.
- API REST documentada con OpenAPI.
- CI: compilación, tests con Testcontainers y análisis estático.

**Criterios de cierre:**

- 0 huecos y 0 números repetidos con 50 hilos emitiendo 1000 facturas en la misma serie.
- Lo mismo con dos series de la misma empresa a la vez, y dos empresas que emiten en paralelo sin esperarse.
- Test de propiedades: para cualquier factura generada, la suma de las líneas cuadra con las bases, las cuotas y el total.
- Ningún usuario puede leer ni modificar datos de otra empresa: un test por cada endpoint.
- `docker compose up` levanta todo con datos de ejemplo.

## M2 · Registro de facturación, huella y PDF

**Entregables:**

- Registros de alta y de anulación, con su huella encadenada en una cadena por empresa, y su número de instalación.
- Comprobación del registro anterior antes de generar uno nuevo (art. 7.i de la orden). Es voluntaria en VERI\*FACTU (art. 3), pero se hace.
- Verificador de la cadena completa de una empresa.
- Permisos y triggers que impiden modificar o borrar registros.
- XML de cada registro, validado contra los XSD.
- PDF de la factura con el código QR.

**Criterios de cierre:**

- La huella coincide con los tres ejemplos oficiales de la AEAT y con su registro de ejemplo (los cuatro vectores de `m0/huellas.mjs`).
- Test de propiedades: el verificador detecta cualquier alteración de cualquier campo de cualquier registro.
- El usuario de la aplicación no puede modificar ni borrar un registro en la base de datos (test).
- El XML de todos los registros de los tests valida contra `SuministroLR.xsd`.
- La URL del QR que genera huella para la factura de ejemplo de la especificación del QR coincide con la oficial, y el cotejo público de pruebas responde «Encontrada». Es un test que se lanza a mano, porque depende de la red.

## M3 · Envío a la AEAT (versión 1.1.0)

Va después de la 1.0.0 ([recorte](m1/recorte-v1.md)).

**Entregables:**

- Outbox y proceso de envío por lotes con control de flujo.
- Cliente SOAP generado a partir del WSDL, con TLS mutuo probado contra WireMock con una CA de pruebas propia.
- Tratamiento de cada estado de respuesta, de los duplicados (3000), de los rechazados (se corrigen y se reenvían) y de los aceptados con errores (se subsanan).
- Simulador de la AEAT para los tests, el CI y la demo. Es el único destino de los envíos: sin certificado no se envía a la AEAT (ADR-002).
- Prueba de caos: caídas del proceso, tiempos agotados, errores 5xx y rechazos parciales.
- Panel con el estado de los envíos y alerta si un registro lleva demasiado tiempo pendiente.

**Criterios de cierre:**

- 0 registros perdidos y 0 duplicados en la prueba de caos.
- Nunca se envía antes de `TiempoEsperaEnvio` ni más de 1000 registros a la vez (test con reloj simulado).
- Latencia p95 desde que se emite la factura hasta que su registro queda `Correcto` ≤ `TiempoEsperaEnvio` + 10 s *(provisional)*.
- Los ejemplos de petición de la descripción del servicio web pasan por el simulador con el resultado que dice la documentación.
- Hay un test del simulador por cada código de `errores.properties` que trata la v1, y cada regla cita su fuente.

## M4 · Front-end, demo y publicación

**Entregables:**

- Aplicación Angular: inicio de sesión, facturas, clientes, libro de facturas emitidas y auditoría.
- Demo desplegada en un proveedor de nube (ADR-010), con datos de ejemplo y un usuario por rol. No envía los registros.
- README en inglés y en castellano con «pruébalo en un minuto», diagrama C4 y enlace a la OpenAPI.
- Versión 1.0.0 publicada.
- Artículo técnico.

**Criterios de cierre:**

- Test de Playwright del flujo completo: emitir, descargar el PDF y ver su registro.
- 0 errores graves de accesibilidad con axe.
- Desde el README se entra en la demo con un usuario de prueba en menos de un minuto.

## Decisiones pendientes (futuros ADRs)

| ADR | Decisión | Hito |
|---|---|---|
| 001 | Arquitectura general y stack. *Aceptada el 14-12-2026:* [monolito modular en Java 25 y Spring Boot, PostgreSQL, Angular fino y Keycloak solo para autenticar](adr/001-arquitectura-y-stack.md) | M0 |
| 002 | Entorno de pruebas real de la AEAT o simulador. *Aceptada el 14-12-2026:* [solo un simulador propio, sin certificado](adr/002-entorno-de-pruebas-y-simulador.md) | M0 |
| 003 | Acceso a datos: jOOQ o JPA. *Aceptada el 28-12-2026:* [Spring Data JPA para el CRUD y `JdbcClient` con SQL explícito para la numeración, la cadena y los registros](adr/003-acceso-a-datos.md) | M1 |
| 004 | Aislamiento entre empresas: filtro en la aplicación o Row-Level Security. *Propuesta el 14-12-2026:* [Row-Level Security, con la empresa activa fijada en cada transacción](adr/004-aislamiento-entre-empresas.md) | M1 |
| 005 | Numeración sin huecos. *Propuesta el 14-12-2026:* [un contador por serie y año en la transacción que emite, con el año en la serie](adr/005-numeracion-sin-huecos.md) | M1 |
| 006 | Redondeo de importes. *Propuesta el 14-12-2026:* [`HALF_UP` al céntimo, por línea y por tipo de IVA, y siempre dos decimales](adr/006-redondeo-de-importes.md) | M1 |
| 007 | Inmutabilidad de los registros en la base de datos. *Propuesta el 28-12-2026:* [permisos, un trigger y un sello interno encadenado](adr/007-inmutabilidad-de-los-registros.md) | M2 |
| 008 | Cliente SOAP y gestión del certificado | M3 |
| 009 | Outbox y planificación de los envíos | M3 |
| 010 | Despliegue de la demo. *Propuesta el 28-12-2026:* [Cloud Run con PostgreSQL en Neon](adr/010-despliegue-de-la-demo.md) | M4 |
| 011 | Licencia. *Propuesta el 28-12-2026:* [MIT](adr/011-licencia.md) | M4 |
| 012 | Datos del productor y del emisor. *Propuesta el 14-12-2026:* [el productor por configuración, las empresas en la base de datos, solo los NIF de ejemplo de la AEAT y ninguna declaración responsable](adr/012-datos-del-productor-y-del-emisor.md) | M1 |
| 014 | Inicio de sesión. *Aceptada el 28-12-2026:* [Spring Security con los usuarios en la base de datos](adr/014-inicio-de-sesion-con-spring-security.md) | M1 |
| 013 | Cadena por empresa, número de instalación, `IndicadorMultiplesOT` y reinicios de la demo. *Propuesta el 28-12-2026:* [una cadena por empresa y los indicadores calculados](adr/013-cadena-por-empresa.md) | M2 |
