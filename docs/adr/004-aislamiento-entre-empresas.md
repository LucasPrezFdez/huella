# ADR-004 · Aislamiento entre empresas: Row-Level Security de PostgreSQL, con la empresa activa fijada en cada transacción

- **Estado:** propuesta
- **Fecha:** 14-12-2026, al empezar el M1
- **Deciden:** el usuario y el asistente

## Contexto y problema

huella lleva varias empresas en una sola instalación. La orden obliga a gestionar por separado los registros de cada obligado (art. 2.a), y el RRSIF, a tenerlos «diferenciados» (art. 7.a) ([`m0/04-05-multiempresa-y-fiscal.md`](../m0/04-05-multiempresa-y-fiscal.md), §A.1). El criterio del M1 es que ningún usuario pueda leer ni modificar datos de otra empresa, con un test por cada endpoint ([`plan.md`](../plan.md)).

Lo que condiciona la solución:

- **Usuarios en varias empresas.** Un usuario pertenece a varias empresas, con un rol en cada una. La pertenencia y el rol viven en la base de datos de huella ([ADR-001](001-arquitectura-y-stack.md)). En cada petición trabaja con una empresa activa, que la interfaz muestra siempre (art. 2.d de la orden).
- **Dos formas de acceder a los datos** ([ADR-003](003-acceso-a-datos.md)): Spring Data JPA y `JdbcClient`, en la misma transacción.
- **Trabajo fuera de las peticiones:**
  - los listeners de Spring Modulith corren en otro hilo y en una transacción nueva;
  - el *outbox* del M3 envía lotes de una sola empresa;
  - el verificador de la cadena del M2 recorre una empresa.
- **El pool de conexiones.** HikariCP (7.1.0 en Spring Boot 4.2.0) reutiliza las conexiones. Al devolverlas solo restaura el *autocommit*, el aislamiento, el modo de solo lectura, el catálogo, el esquema y el tiempo de espera de red. Una variable puesta con `SET` se queda en la conexión y la ve la petición siguiente.
- **Cómo funciona la RLS en PostgreSQL 19** (documentación oficial, ver notas):
  - los superusuarios y los roles con `BYPASSRLS` se la saltan siempre;
  - el dueño de la tabla también, salvo con `FORCE ROW LEVEL SECURITY`;
  - con la RLS activada y sin políticas, no se ve ni se modifica ninguna fila;
  - las comprobaciones de claves primarias, únicas y ajenas se saltan la RLS;
  - `set_config(…, true)` y `SET LOCAL` duran hasta el final de la transacción, se confirme o se deshaga.
- **Los tests.** La imagen oficial de PostgreSQL crea su usuario como superusuario, y Testcontainers conecta con ese usuario por defecto. Un test que conecta así no prueba la RLS.

¿Cómo se garantiza que cada consulta solo ve y solo modifica los datos de la empresa activa?

## Factores de la decisión

- **Una fuga es el peor fallo posible:** son datos fiscales de los clientes de otra empresa.
- **Fallar cerrado:** un olvido tiene que dar cero filas o un error, nunca datos de otra empresa.
- **Cubrir JPA y `JdbcClient`** sin escribir el filtro dos veces.
- **Funcionar con el pool, con hilos asíncronos y con procesos programados.**
- **Comprobable con tests:** por endpoint (criterio del M1) y por tabla.
- **Cabe en una persona:** una base de datos, un esquema y Flyway una sola vez.
- **Coherencia** con el ADR-007 (el rol de la aplicación no puede modificar registros) y con el ADR-013 (una cadena por empresa).

## Opciones consideradas

- **A. Filtro explícito en la aplicación:** cada consulta lleva `empresa_id = :empresa`.
- **B. Filtro automático en la aplicación:** `@TenantId` o `@Filter` de Hibernate, o un `VisitListener` de jOOQ.
- **C. Row-Level Security de PostgreSQL**, con la empresa activa fijada con `set_config(…, true)` al empezar cada transacción, y la aplicación conectada con un rol que no es dueño de las tablas.
- **D. Un esquema por empresa.**
- **E. Una base de datos por empresa.**

## Decisión

Opción elegida: **C, Row-Level Security con la empresa activa fijada en cada transacción**, porque la garantía queda en la base de datos, cubre todas las formas de acceso del ADR-003 y, si algo se olvida, falla cerrado.

La aplicación sigue comprobando quién pertenece a qué empresa y con qué rol. La RLS no sustituye eso: impide que un error en el código mezcle empresas.

- **Dos roles de PostgreSQL:**
  - `huella_owner`, dueño del esquema. Solo lo usa Flyway (`spring.flyway.user`).
  - `huella_app`, el de la aplicación: sin `SUPERUSER`, sin `BYPASSRLS` y sin ser dueño de nada. Solo tiene los permisos que le dan las migraciones. El ADR-007 le quitará `UPDATE` y `DELETE` en los registros.
  - La aplicación no arranca si su rol es superusuario, tiene `BYPASSRLS` o es dueño de alguna tabla.
  - Los dos roles los crea un script de inicio del contenedor de PostgreSQL, el mismo en Docker Compose y en los tests.
- **Las tablas de empresa:**
  - llevan `empresa_id NOT NULL`, `ENABLE` y `FORCE ROW LEVEL SECURITY`, y una política con `USING` y `WITH CHECK` sobre la empresa activa;
  - sus claves únicas y sus claves ajenas incluyen `empresa_id`. Por ejemplo, la factura apunta a `cliente (empresa_id, id)`. Como esas comprobaciones se saltan la RLS, es la forma de que una factura no pueda apuntar a un cliente de otra empresa.
- **Las tablas globales** forman una lista cerrada: empresas, usuarios, pertenencias con su rol, tipos de IVA, y las tablas de Flyway y de Spring Modulith. No llevan RLS. Solo las usa el módulo `empresas`, y siempre filtrando por el usuario autenticado.
- **La empresa activa va en la ruta:** `/api/empresas/{empresaId}/…`.
  - Un filtro de seguridad comprueba que el usuario pertenece a esa empresa y carga su rol. Si no pertenece, responde 403.
  - El rol (por ejemplo, la gestoría que solo consulta) se comprueba en la aplicación, no en la RLS.
- **Fijar la empresa:**
  - La primera sentencia de cada transacción con empresa es `set_config('huella.empresa_id', …, true)`. Es local: desaparece en el `COMMIT` o en el `ROLLBACK`, así que la conexión vuelve limpia al pool. Nunca un `SET` de sesión.
  - Lo hace un solo componente. El mecanismo exacto se elige en el prototipo del ADR-003.
  - Los listeners asíncronos y los procesos programados no tienen petición. La empresa viaja en el evento o en el lote, y se fija al empezar su transacción.
- **Las políticas leen la empresa con `NULLIF(…, '')`.** Sin empresa fijada, la política da `NULL`: cero filas al leer y un error al escribir. El `NULLIF` hace falta porque, después de una transacción que fijó la variable, la conexión devuelve `''` y no `NULL`.
- **Con JPA:** sin *open-in-view* y sin caché de segundo nivel (ADR-003). Los dos harían consultas, o darían datos, fuera de la transacción con empresa.

Ejemplo (ilustrativo; el tipo de `empresa_id` lo fija el esquema del M1):

```sql
CREATE FUNCTION empresa_activa() RETURNS uuid LANGUAGE sql STABLE
  AS $$ SELECT NULLIF(current_setting('huella.empresa_id', true), '')::uuid $$;
ALTER TABLE factura ENABLE ROW LEVEL SECURITY;
ALTER TABLE factura FORCE ROW LEVEL SECURITY;
CREATE POLICY por_empresa ON factura
  USING (empresa_id = empresa_activa()) WITH CHECK (empresa_id = empresa_activa());
-- Primera sentencia de cada transacción, desde la aplicación:
SELECT set_config('huella.empresa_id', :empresa, true);
```

### Consecuencias

- Bien, porque el filtro está en la base de datos: vale para JPA, para `JdbcClient`, para las consultas nativas y para lo que venga después.
- Bien, porque falla cerrado. Olvidar fijar la empresa da cero filas o un error, y los tests lo ven. Olvidar un `WHERE` en un filtro de la aplicación da una fuga sin ningún error.
- Bien, porque `set_config(…, true)` muere con la transacción: el pool no arrastra la empresa de una petición a otra.
- Bien, porque encaja con el resto: los dos roles son los mismos que necesita el ADR-007, la cadena por empresa del M2 es una tabla más con RLS, y cada lote del *outbox* ya es de una sola empresa.
- Bien, porque se puede demostrar: RLS, roles, transacciones y pool, con sus tests.
- Mal, porque cuesta más depurar: una consulta que no devuelve nada puede ser una empresa sin fijar. Lo mitiga anotar la empresa activa en el log de cada transacción.
- Mal, porque los tests tienen que conectar como `huella_app`, no con el usuario por defecto de Testcontainers, que es superusuario. Si no, la RLS no se aplica y todo pasa.
- Mal, porque `FORCE` también afecta a Flyway. Una migración que toque datos de una empresa tiene que fijarla, y una que recorra todas tiene que quitar y volver a poner `FORCE` dentro de la misma transacción.
- Mal, porque las tablas globales dependen del filtro de la aplicación. Son pocas y solo las toca un módulo.
- Mal, porque cada consulta lleva un predicado más. Con índices que empiezan por `empresa_id` no debería notarse a esta escala, pero no está medido.
- Pendiente: el mecanismo que fija la empresa al empezar cada transacción (prototipo del ADR-003).
- Pendiente: cómo encuentran trabajo los procesos sin petición, el *outbox* del M3 y el verificador del M2. La idea es recorrer las empresas desde la tabla global y fijar una por transacción. Se cierra en el ADR-009 y en el ADR-013.
- Pendiente: si los datos de ejemplo de la demo se cargan desde la aplicación, con la empresa fijada, o con migraciones que la fijan.

### Confirmación

- **Un test por cada endpoint** (criterio del M1), con dos empresas y un usuario de la empresa A:
  - con la ruta de la empresa B, responde 403;
  - con un identificador de B bajo la ruta de A, responde 404 al leer, al modificar y al borrar, y la fila de B no cambia.
- **Un test de cobertura** recorre los endpoints registrados en Spring y falla si alguno no tiene su test de aislamiento.
- **Un test del esquema**, sobre el catálogo de PostgreSQL:
  - toda tabla con `empresa_id` que no esté en la lista de globales tiene la RLS activada y forzada, y al menos una política;
  - toda clave ajena entre tablas de empresa incluye `empresa_id`.
- **Un test del rol:** la aplicación conecta como `huella_app`, que no es superusuario, no tiene `BYPASSRLS` y no es dueño de ninguna tabla. Otro test comprueba que con el rol del dueño la aplicación no arranca.
- **Tests de fallo cerrado y de pool**, con el pool a una sola conexión:
  - sin empresa fijada, una lectura da cero filas y una escritura da un error;
  - transacciones seguidas de A y de B por la misma conexión nunca ven datos de la otra.
- **Un test de listener:** un evento de la empresa A, procesado en otro hilo, solo ve datos de A.
- Los tests de concurrencia del M1 (ADR-003) corren con la RLS activa y como `huella_app`.

## Pros y contras de las opciones

### A. Filtro explícito en la aplicación

- Bien, porque se ve en cada consulta y no depende de PostgreSQL.
- Mal, porque falla abierto: un `WHERE` olvidado es una fuga silenciosa, y solo la detectan los tests por endpoint.
- Mal, porque con JPA y `JdbcClient` hay que repetirlo en cada consulta de las dos.

### B. Filtro automático en la aplicación

- Bien, porque `@TenantId` de Hibernate rellena la empresa al guardar y filtra las consultas de la sesión sin escribir nada más.
- Mal, porque no cubre el SQL nativo: «Native SQL queries are not automatically filtered by tenant id» (Hibernate 7.4). Tampoco cubre `JdbcClient`, que el ADR-003 usa en el camino crítico.
- Mal, porque los `@Filter` de Hibernate no se aplican a `find()` ni a las asociaciones `@ManyToOne`, y la documentación dice que es así a propósito.
- Mal, porque en jOOQ las *Policies* son de pago, y con el `VisitListener` de la edición open source hay que escribir la transformación a mano. Además, el ADR-003 no usa jOOQ.

### C. Row-Level Security con la empresa por transacción

- Bien y mal, por lo dicho en la Decisión.

### D. Un esquema por empresa

- Bien, porque el aislamiento es fuerte y Hibernate lo soporta.
- Mal, porque Flyway tiene que migrar cada esquema, y dar de alta una empresa en la demo crea un esquema en caliente.
- Mal, porque el esquema se elige en la conexión (`search_path`), y vuelve el problema del pool.
- Mal, porque los usuarios, las pertenencias y la lista de empresas de un usuario cruzan esquemas.

### E. Una base de datos por empresa

- Bien, porque es el aislamiento máximo.
- Mal, porque necesita un pool por empresa y deja los usuarios y las pertenencias en otra base de datos. Es desproporcionado para una demo y para una persona.

## Más información

- [`plan.md`](../plan.md): criterios de cierre del M1 y del M2.
- [`propuesta.md`](../propuesta.md): «Retos técnicos» 4.
- Anexo del M0 [`m0/04-05-multiempresa-y-fiscal.md`](../m0/04-05-multiempresa-y-fiscal.md): §A.1 (norma) y §A.4 (implicaciones para el diseño).
- Fuentes, versiones y dudas abiertas: [`m1/003-004-acceso-a-datos-y-aislamiento.md`](../m1/003-004-acceso-a-datos-y-aislamiento.md).
- Relacionados:
  - ADR-001 (roles por empresa en la base de datos);
  - ADR-003 (acceso a datos y prototipo);
  - ADR-007 (inmutabilidad de los registros);
  - ADR-009 (*outbox*);
  - ADR-013 (cadena por empresa).
