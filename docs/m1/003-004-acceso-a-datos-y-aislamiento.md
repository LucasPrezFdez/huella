# M1 · Fuentes y dudas abiertas del ADR-003 y el ADR-004

> Anexo del M1, escrito el 14-12-2026 al redactar como propuesta el [ADR-003](../adr/003-acceso-a-datos.md) (acceso a datos) y el [ADR-004](../adr/004-aislamiento-entre-empresas.md) (aislamiento entre empresas). Las dudas abiertas las resuelve el prototipo de la numeración, la primera tarea del M1.

Fecha: 14-12-2026. **Verificado**: abrí la fuente y leí lo que cito. **Según la búsqueda**: sale de un resultado de búsqueda que no abrí. **Sin verificar**: no lo he podido comprobar. **Deducido**: se sigue de fuentes verificadas, pero ninguna lo dice tal cual.

## Método

- Leí los documentos de huella que pedía el encargo. No he modificado nada en la carpeta del proyecto.
- Las versiones salen de las páginas oficiales, de la API de GitHub (`gh api`) y de los metadatos de Maven Central.
- De lacre solo miré su `pom.xml` y busqué palabras clave en su `docs/documentacion.md`. No leí su código, como pide `propuesta.md` («Riesgos»).
- No instalé nada ni lancé ningún build. Para leer páginas largas de Hibernate usé `curl` y un script de Node de usar y tirar, que ya he borrado.

## Fuentes

### Versiones vigentes

| Fuente | URL | Qué confirma | Estado |
|---|---|---|---|
| Política de versiones de PostgreSQL | https://www.postgresql.org/support/versioning/ | 19.0 (19-11-2026, fin de soporte 19-11-2031); 18.7 (fin 14-11-2030); 17.12; 16.16; 15.20 | Verificado |
| Notas de PostgreSQL 19.0 | https://www.postgresql.org/docs/release/19.0/ | Salió el 19-11-2026. No cambia nada de RLS, `set_config` ni variables propias. Añade `INSERT … ON CONFLICT DO SELECT … RETURNING` | Verificado |
| Notas de PostgreSQL 18.0 | https://www.postgresql.org/docs/release/18.0/ | `OLD` y `NEW` en `RETURNING` desde la 18. `pg_dump --no-policies` | Verificado |
| Versión de Spring Boot | `gh api repos/spring-projects/spring-boot/releases/tags/v4.2.0` y https://github.com/spring-projects/spring-boot/releases | 4.2.0 publicada el 2026-11-19 y marcada como «Latest». El mismo día, 4.1.3 y 4.0.10 | Verificado |
| Dependencias gestionadas por Spring Boot 4.2.0 | https://github.com/spring-projects/spring-boot/blob/v4.2.0/platform/spring-boot-dependencies/build.gradle y `gradle.properties` en la misma etiqueta | Hibernate 7.4.15.Final, jOOQ 3.21.9, Flyway 12.11.0, HikariCP 7.1.0, PostgreSQL JDBC 42.7.14, Testcontainers 2.0.5, Spring Data 2026.1.0, Spring Framework 7.1.0 | Verificado |
| Versiones de Hibernate ORM | https://hibernate.org/orm/releases/ | 7.4 es la última estable (7.4.18.Final; Java 17, 21, 25 o 26; Jakarta Persistence 3.2). 8.0 está en desarrollo (8.0.0.CR3, Jakarta Persistence 4.0) | Verificado |
| Spring Data JPA | https://docs.spring.io/spring-data/jpa/reference/jpa/locking.html | La documentación estable es la 4.2.0 | Verificado |
| Spring Framework | https://docs.spring.io/spring-framework/reference/data-access/jdbc/core.html | La documentación estable es la 7.1.0 | Verificado |
| Spring Modulith | https://docs.spring.io/spring-modulith/reference/events.html y Maven Central (`spring-modulith-core`) | 2.2.0 (metadatos de Maven Central del 19-11-2026) | Verificado |
| Versiones de jOOQ | https://www.jooq.org/download/versions y Maven Central (`org.jooq:jooq`) | Última: 3.21.10 (metadatos de Maven Central del 17-11-2026). La edición open source 3.21 pide Java 21 o posterior | Verificado |
| Plugin de Testcontainers para jOOQ | https://github.com/testcontainers/testcontainers-jooq-codegen-maven-plugin y Maven Central | Levanta la base de datos, aplica Flyway o Liquibase y genera el código. Va por la 0.0.5 (metadatos del 01-12-2026) | Verificado |

### PostgreSQL 19 (documentación «current»)

| Fuente | URL | Qué confirma | Estado |
|---|---|---|---|
| 5.9 Row Security Policies | https://www.postgresql.org/docs/current/ddl-rowsecurity.html | «Superusers and roles with the BYPASSRLS attribute always bypass the row security system». El dueño también, salvo con `FORCE`. Sin políticas: «default-deny». «Referential integrity checks, such as unique or primary key constraints and foreign key references, always bypass row security». `TRUNCATE` y `REFERENCES` no están sujetos a la RLS | Verificado |
| CREATE POLICY | https://www.postgresql.org/docs/current/sql-createpolicy.html | `USING` que da falso o `NULL`: la fila no se ve y no hay error. `WITH CHECK` que da falso o `NULL`: error. `SELECT FOR UPDATE/SHARE` también aplica el `USING` de las políticas de `UPDATE` (por eso la política del ADR-004 es para todos los comandos). Las filas de `RETURNING` que no pasan la política de `SELECT` dan error. Las comprobaciones de integridad permiten saber si un valor existe. Las funciones `LEAKPROOF` pueden evaluarse antes que la política | Verificado |
| ALTER TABLE | https://www.postgresql.org/docs/current/sql-altertable.html | `FORCE ROW LEVEL SECURITY` aplica las políticas también al dueño. Por defecto, no | Verificado |
| CREATE ROLE | https://www.postgresql.org/docs/current/sql-createrole.html | `NOBYPASSRLS` y `NOSUPERUSER` son los valores por defecto. Solo un superusuario o un rol con `BYPASSRLS` puede dar `BYPASSRLS`. `pg_dump` pone `row_security` a `off` | Verificado |
| 9.29 Funciones de administración | https://www.postgresql.org/docs/current/functions-admin.html | `set_config(…, true)` «will only apply during the current transaction». `current_setting(…, true)` devuelve `NULL` si la variable no existe | Verificado |
| SET | https://www.postgresql.org/docs/current/sql-set.html | `SET LOCAL` dura hasta el final de la transacción, «whether committed or not». Fuera de una transacción solo da un aviso y no hace nada. Volver a un *savepoint* anterior también lo deshace | Verificado |
| 19.16 Opciones propias | https://www.postgresql.org/docs/current/runtime-config-custom.html | Se acepta cualquier nombre de dos partes con punto (como `huella.empresa_id`) como variable propia | Verificado |
| 13.3 Bloqueos explícitos | https://www.postgresql.org/docs/current/explicit-locking.html | `FOR UPDATE` bloquea la fila hasta el final de la transacción. Para evitar interbloqueos, pedir los bloqueos siempre en el mismo orden. Los cerrojos consultivos de transacción se liberan solos al terminar | Verificado |
| UPDATE | https://www.postgresql.org/docs/current/sql-update.html | `RETURNING` puede devolver los valores antiguos y los nuevos (`OLD.col`, `NEW.col`) | Verificado |
| Lista pgsql-bugs: «Transaction local custom settings set to '' rather than removed entirely after transaction ends» | https://www.postgresql.org/message-id/CA%2BQ86ij0KDCB0G45G509-8q0DNR611gcKG-sSM83GA1EBL7boA%40mail.gmail.com | Mensaje de 2018: tras una transacción con `SET LOCAL` de una variable propia, `current_setting` devuelve `''` el resto de la sesión, no `NULL`. Por eso el `NULLIF` del ADR-004. Hay hilos posteriores (2023 y 2024) sobre lo mismo | Verificado el de 2018. Que siga igual en la 19: sin verificar (lo comprueba un test del ADR-004) |

### Hibernate 7.4

| Fuente | URL | Qué confirma | Estado |
|---|---|---|---|
| Introducción a Hibernate 7.4 (7.4.18), §9.5 Multi-tenancy | https://docs.hibernate.org/orm/7.4/introduction/html_single/ | Las tres formas (base de datos, esquema, discriminador). Con `@TenantId`, «Native SQL queries are not automatically filtered by tenant id; you'll have to do that part yourself». Para esquemas, `TenantSchemaMapper` | Verificado |
| La misma, §9.1 Filters | La misma URL | «filters are not applied to @ManyToOne associations, nor to find(). This is completely by design» | Verificado |
| Guía de usuario de Hibernate 7.4, cap. 24 y §3.15.2 | https://docs.hibernate.org/orm/7.4/userguide/html_single/ | `@TenantId` se rellena al guardar. La empresa se pasa al abrir la sesión (`CurrentTenantIdentifierResolver`). Una entidad `@Immutable` ignora los cambios: «Hibernate will skip any modification, therefore no SQL UPDATE statement is executed». Una consulta nativa por `EntityManager` vacía antes la sesión | Verificado |
| Dialecto de PostgreSQL en la etiqueta 7.4.15 | https://github.com/hibernate/hibernate-orm/blob/7.4.15/hibernate-core/src/main/java/org/hibernate/dialect/PostgreSQLDialect.java | `getForUpdateString()` devuelve `" for no key update"`, que es lo que usa `PESSIMISTIC_WRITE`. Admite `SKIP LOCKED` y `NOWAIT`. Versión mínima de PostgreSQL: 14 | Verificado |

### Spring

| Fuente | URL | Qué confirma | Estado |
|---|---|---|---|
| Javadoc de `JpaTransactionManager` (7.1.0) | https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/orm/jpa/JpaTransactionManager.html | «supports direct DataSource access within a transaction (i.e. plain JDBC code working with the same DataSource)». La conexión se toma del `EntityManager`. Necesita un `JpaDialect` del proveedor | Verificado |
| Referencia JDBC de Spring Framework 7.1.0 | https://docs.spring.io/spring-framework/reference/data-access/jdbc/core.html | `JdbcClient` existe desde la 6.1 y une las sentencias de `JdbcTemplate` y `NamedParameterJdbcTemplate` | Verificado |
| Javadoc de `TransactionExecutionListener` (7.1.0) | https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/transaction/TransactionExecutionListener.html | Tiene `afterBegin`, desde la 6.1, pero «is primarily meant for observation and statistics». No conviene usarlo para fijar la empresa sin probarlo | Verificado |
| Bloqueos en Spring Data JPA 4.2.0 | https://docs.spring.io/spring-data/jpa/reference/jpa/locking.html | `@Lock` en métodos de consulta y en métodos CRUD redeclarados | Verificado |
| `JpaBaseConfiguration` de Spring Boot 4.2.0 | https://github.com/spring-projects/spring-boot/blob/v4.2.0/module/spring-boot-jpa/src/main/java/org/springframework/boot/jpa/autoconfigure/JpaBaseConfiguration.java | *Open-in-view* activado si no se configura (`matchIfMissing = true`), con el aviso «spring.jpa.open-in-view is enabled by default» | Verificado |
| Cómo inicializar datos, Spring Boot 4.2.0 | https://docs.spring.io/spring-boot/how-to/data-initialization.html | `spring.flyway.url`, `user` y `password` dan a Flyway su propia conexión. Basta con `url` o `user`; lo que falte se toma de `spring.datasource` | Verificado |
| Eventos de Spring Modulith 2.2.0 | https://docs.spring.io/spring-modulith/reference/events.html | `@ApplicationModuleListener` es el atajo de `@Async`, `@Transactional(REQUIRES_NEW)` y `@TransactionalEventListener`: otro hilo y otra transacción. El registro de publicaciones tiene implementación JPA y JDBC | Verificado |

### jOOQ

| Fuente | URL | Qué confirma | Estado |
|---|---|---|---|
| Matriz de soporte | https://www.jooq.org/download/support-matrix | «The jOOQ Open Source Edition always supports the latest dialect version». Mínimo de la edición open source: PostgreSQL 18 para la 3.21 y la 3.22, 17 para la 3.20. Las de pago listan de la 9.3 a la 18. La 19 no aparece | Verificado |
| Licencias | https://www.jooq.org/legal/licensing | El *runtime*, `jooq-meta` y `jooq-codegen` son Apache-2.0 | Verificado |
| *Policies* (manual 3.21) | https://www.jooq.org/doc/latest/manual/sql-building/queryparts/policies/ | «Supported by ❌ Open Source Edition ✅ Express ✅ Professional ✅ Enterprise». Son la forma de jOOQ de hacer RLS en el cliente | Verificado |
| `VisitListener` (manual) | https://www.jooq.org/doc/latest/manual/sql-building/queryparts/custom-sql-transformation/ y https://blog.jooq.org/implementing-client-side-row-level-security-with-jooq/ | El `VisitListener` está en la edición open source y sirve para filtrar por empresa, escribiendo la transformación | Según la búsqueda (la URL del manual que probé daba 404) |
| `DDLDatabase` (manual 3.21) | https://www.jooq.org/doc/latest/manual/code-generation/codegen-meta-sources/codegen-ddl/ | Aplica los scripts a un H2 en memoria y genera el código de ahí. Lo que jOOQ no entiende se marca con `[jooq ignore start]` y `[jooq ignore stop]` | Verificado |

### Pool, contenedores y lacre

| Fuente | URL | Qué confirma | Estado |
|---|---|---|---|
| `PoolBase.java` de HikariCP (rama `dev`) | https://github.com/brettwooldridge/HikariCP/blob/dev/src/main/java/com/zaxxer/hikari/pool/PoolBase.java | `resetConnectionState` solo restaura el modo de solo lectura, el *autocommit*, el aislamiento, el catálogo, el tiempo de espera de red y el esquema. No toca las variables de sesión de PostgreSQL | Verificado en el código de la rama `dev`, no en la etiqueta 7.1.0 |
| Documentación de la imagen `postgres` | https://github.com/docker-library/docs/blob/master/postgres/content.md | `POSTGRES_USER` «will create the specified user with superuser power» | Verificado |
| `PostgreSQLContainer` de Testcontainers 2.0.5 | https://github.com/testcontainers/testcontainers-java/blob/2.0.5/modules/postgresql/src/main/java/org/testcontainers/postgresql/PostgreSQLContainer.java | Usuario por defecto `test`, pasado como `POSTGRES_USER`: es superusuario | Verificado |
| `pom.xml` de lacre | https://github.com/manuel-umu/lacre/blob/main/pom.xml | `spring-boot-starter-data-jdbc`, sin JPA ni jOOQ. Padre: Spring Boot 4.1.2 | Verificado |
| `docs/documentacion.md` de lacre | https://github.com/manuel-umu/lacre/blob/main/docs/documentacion.md | «Se usa Spring Data JDBC sin JPA. […] para las consultas de lectura se utiliza `JdbcClient` y SQL explícito». Rol de la aplicación con solo `SELECT` e `INSERT`; cerrojo consultivo por obligado | Verificado |

### Mercado

| Fuente | URL | Qué confirma | Estado |
|---|---|---|---|
| Recuento de ofertas de huella | `docs/m0/07-tecnologias.md` | JPA/Hibernate: 0 de 20. jOOQ: 0. Spring o Spring Boot: 4 de las 7 ofertas Java | Verificado (documento del proyecto) |
| JetBrains, *The State of Java 2025* | https://lp.jetbrains.com/the-state-of-java-2025 | No pregunta por bibliotecas de acceso a datos. Solo frameworks web (Spring, 65 %) y herramientas de build | Verificado. Es un resultado negativo: no hay dato para «JPA es lo habitual» |

## Dudas abiertas

1. **«JPA es lo habitual en Spring Boot»** es una inferencia. Ni la muestra de ofertas ni la encuesta de JetBrains lo miden. El ADR-003 lo dice así.
2. **jOOQ 3.21 y PostgreSQL 19.** La matriz de la edición open source llega a la 18. Si algún día se reconsidera jOOQ, hay que comprobarlo o quedarse en la 18 (con soporte hasta noviembre de 2030).
3. **Qué versión de PostgreSQL usar en el M1.** No lo decide ningún ADR. Con JPA y `JdbcClient` valen la 18 y la 19: Hibernate 7.4 pide la 14 o posterior. `RETURNING` con `OLD` y `NEW` pide la 18. Propuesta: la imagen de la 18 o la 19 fijada por versión menor en Docker Compose y en Testcontainers, la misma en los dos.
4. **`@TenantId` y `find()`.** La documentación de Hibernate 7.4 no dice si `@TenantId` filtra la carga por identificador. Sin verificar. No afecta a la decisión, porque el ADR-004 no usa `@TenantId`.
5. **`RETURNING` en HQL de Hibernate 7.4.** Sin verificar. El ADR-003 usa `JdbcClient` para eso.
6. **`flush()` antes de `JdbcClient`.** Deducido: Hibernate vacía la sesión antes de las consultas que pasan por él, y `JdbcClient` no pasa. Lo comprueba el prototipo.
7. **Dónde fijar la empresa al empezar la transacción.** Hay tres candidatos y ninguno está probado:
   - un aspecto alrededor de los servicios transaccionales, que se ejecute después de abrir la transacción;
   - una subclase del `JpaDialect` de Hibernate que lo haga en `beginTransaction`;
   - un `TransactionExecutionListener`, cuya documentación dice que es para observar, no para gestionar recursos.

   En los listeners de Spring Modulith la transacción empieza antes del método, así que allí la empresa se fija dentro del método, con la del evento. Se decide en el prototipo del ADR-003.
8. **La RLS y los ids que vienen del cliente.** `save()` de Spring Data JPA hace `merge` con las entidades que ya tienen id. Si el id es de otra empresa, la RLS no deja ver la fila y Hibernate intentaría un `INSERT`. Ese `INSERT` falla por la clave primaria o por el `WITH CHECK`, pero daría 500 en vez de 404. Regla: cargar siempre la entidad antes de modificarla, y que el test por endpoint compruebe el 404. Deducido, sin probar.
9. **Testcontainers y `@ServiceConnection`.** La conexión de servicio toma el usuario del contenedor, que es superusuario. Hay que ver en Spring Boot 4.2 cómo dar a la aplicación el usuario `huella_app` y a Flyway `huella_owner` en los tests: propiedades dinámicas, un `JdbcConnectionDetails` propio o un script de inicio. Sin verificar.
10. **Registro de publicaciones de Spring Modulith.** Su tabla es global (sin `empresa_id`) y guarda los eventos de todas las empresas serializados. Es aceptable porque solo la lee la infraestructura, pero cada evento tiene que llevar su empresa. Falta decidir si se usa la implementación JPA o la JDBC.
11. **403 o 404 para quien no pertenece a la empresa de la ruta.** El ADR-004 propone 403. Un 404 no revelaría qué empresas existen, pero con identificadores aleatorios el riesgo es pequeño. Se fija con la OpenAPI del M1.
12. **Rendimiento de las políticas.** No está medido. `current_setting` es `STABLE` y la función `empresa_activa()` también, así que el planificador puede usar un índice sobre `empresa_id`. El tiempo de los tests de concurrencia del prototipo dará una primera cifra.
13. **Quién crea los roles en la demo desplegada (ADR-010).** En Docker Compose y en Testcontainers lo hace el script de inicio del contenedor, como superusuario. En un PostgreSQL gestionado de un proveedor de nube puede haber restricciones. Sin verificar.
14. **El comportamiento de `''`** está verificado en un informe de 2018. Que siga igual en la 19 lo comprueba el test de fallo cerrado del ADR-004.
