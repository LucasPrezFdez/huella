# Registro de decisiones de arquitectura (ADR)

Este registro recoge las decisiones de arquitectura de huella, en español y con el formato [MADR 4.0](https://adr.github.io/madr/).

- Cada ADR se escribe al empezar su hito. La lista completa, con su hito, está en [`plan.md`](../plan.md#decisiones-pendientes-futuros-adrs).
- Una decisión aceptada no se edita: se sustituye por otro ADR.

**Estados:**

- propuesta;
- aceptada;
- rechazada;
- obsoleta;
- sustituida por ADR-NNN;
- pendiente: el ADR aún no está escrito.

| ADR | Decisión | Hito | Estado | Fichero |
|---|---|---|---|---|
| 001 | Arquitectura y stack: monolito modular en Java 25 y Spring Boot, PostgreSQL, Angular fino y Keycloak solo para autenticar | M0 | aceptada (14-12-2026) | [001-arquitectura-y-stack.md](001-arquitectura-y-stack.md) |
| 002 | Entorno de pruebas: solo un simulador propio, sin certificado, con el puerto preparado para el entorno real | M0 | aceptada (14-12-2026) | [002-entorno-de-pruebas-y-simulador.md](002-entorno-de-pruebas-y-simulador.md) |
| 003 | Acceso a datos: Spring Data JPA para el CRUD y SQL explícito con `JdbcClient` para la numeración, la cadena y los registros | M1 | aceptada (28-12-2026) | [003-acceso-a-datos.md](003-acceso-a-datos.md) |
| 004 | Aislamiento entre empresas: Row-Level Security de PostgreSQL, con la empresa activa fijada en cada transacción | M1 | propuesta (14-12-2026) | [004-aislamiento-entre-empresas.md](004-aislamiento-entre-empresas.md) |
| 005 | Numeración sin huecos: un contador por serie y año en la transacción que emite, con el año en la serie | M1 | propuesta (14-12-2026) | [005-numeracion-sin-huecos.md](005-numeracion-sin-huecos.md) |
| 006 | Redondeo de importes: `BigDecimal` y `HALF_UP` al céntimo, por línea y por tipo de IVA, y siempre dos decimales | M1 | propuesta (14-12-2026) | [006-redondeo-de-importes.md](006-redondeo-de-importes.md) |
| 007 | Inmutabilidad de los registros: permisos, un trigger y un sello interno encadenado | M2 | propuesta (28-12-2026) | [007-inmutabilidad-de-los-registros.md](007-inmutabilidad-de-los-registros.md) |
| 008–009 | Ver [`plan.md`](../plan.md#decisiones-pendientes-futuros-adrs) | M3 | pendiente | — |
| 010 | Despliegue de la demo: Cloud Run con PostgreSQL en Neon | M4 | propuesta (28-12-2026) | [010-despliegue-de-la-demo.md](010-despliegue-de-la-demo.md) |
| 011 | Licencia: MIT | M4 | propuesta (28-12-2026) | [011-licencia.md](011-licencia.md) |
| 014 | Inicio de sesión: Spring Security con sesión en el servidor y los usuarios en la base de datos. Sustituye la parte de autenticación del 001 | M1 | aceptada (28-12-2026) | [014-inicio-de-sesion-con-spring-security.md](014-inicio-de-sesion-con-spring-security.md) |
| 012 | Datos del productor y del emisor: el productor por configuración, las empresas en la base de datos, solo los NIF de ejemplo de la AEAT y ninguna declaración responsable | M1 | propuesta (14-12-2026) | [012-datos-del-productor-y-del-emisor.md](012-datos-del-productor-y-del-emisor.md) |
| 013 | Una cadena por empresa, con un número de instalación aleatorio y los indicadores calculados | M2 | propuesta (28-12-2026) | [013-cadena-por-empresa.md](013-cadena-por-empresa.md) |
| 015 | Cobros, inicio y cuentas: los cobros van aparte de la factura, y las empresas y los usuarios se crean desde la aplicación. Amplía el 014 | 1.0.0 | propuesta (28-12-2026) | [015-cobros-y-cuentas.md](015-cobros-y-cuentas.md) |

## Plantilla

Los ficheros se llaman `NNN-titulo.md`, en minúsculas y sin tildes. Cada ADR sigue las secciones de MADR 4.0, en este orden:

1. **Título:** `ADR-NNN · Decisión`.
2. **Metadatos:** estado, fecha y quién decide.
3. **Contexto y problema**, que termina con la pregunta que se decide.
4. **Factores de la decisión.**
5. **Opciones consideradas.** Solo las que se evaluaron de verdad.
6. **Decisión.** Empieza por «Opción elegida: …, porque …». Dentro van:
   - las **Consecuencias**: «Bien, porque…», «Mal, porque…» y «Pendiente: …»;
   - la **Confirmación**: las pruebas y los criterios de cierre que la comprueban.
7. **Pros y contras de las opciones.**
8. **Más información:** enlaces a la propuesta, al plan, a los anexos del M0 y a los ADR relacionados.
