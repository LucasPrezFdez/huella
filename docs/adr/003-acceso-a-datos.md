# ADR-003 · Acceso a datos: Spring Data JPA para el CRUD y SQL explícito con JdbcClient para la numeración, la cadena y los registros

- **Estado:** aceptada el 28-12-2026, con el resultado del prototipo
- **Fecha:** 14-12-2026, al empezar el M1
- **Deciden:** el usuario y el asistente

## Contexto y problema

El [ADR-001](001-arquitectura-y-stack.md) fija Java 25, Spring Boot 4, PostgreSQL y Flyway, y deja abierto el acceso a datos: JPA o jOOQ. Dice que se confirma en el M1 con un prototipo de la numeración. Esto es lo que tiene que resolver el acceso a datos en huella:

- **El CRUD del M1:** empresas, usuarios y roles, clientes, productos, series y facturas con sus líneas.
- **La emisión, que es el camino crítico.** Todo va en una transacción y siempre en este orden ([`m0/04-05-multiempresa-y-fiscal.md`](../m0/04-05-multiempresa-y-fiscal.md), §A.4):
  1. bloquear la cabeza de la cadena de la empresa con `SELECT … FOR UPDATE` (M2);
  2. sumar uno al contador de la serie y leer el número;
  3. guardar la factura, el registro y la fila del *outbox*.

  El criterio del M1 es 0 huecos y 0 números repetidos con 50 hilos y 1000 facturas en una serie. También con dos series de la misma empresa a la vez, y con dos empresas que emiten en paralelo sin esperarse ([`plan.md`](../plan.md)).
- **Registros solo de inserción** (M2, ADR-007): el rol de la aplicación tendrá `SELECT` e `INSERT` en la tabla de registros, y nada más.
- **Aislamiento con Row-Level Security** ([ADR-004](004-aislamiento-entre-empresas.md)): la empresa activa se fija al empezar cada transacción. Todo lo que toque la base de datos tiene que ir por la misma conexión y la misma transacción.

Otros datos:

- **El mercado** ([`m0/07-tecnologias.md`](../m0/07-tecnologias.md)): JPA y jOOQ no aparecen en ninguna de las 20 ofertas. Spring o Spring Boot aparece en 4 de las 7 ofertas Java. Que JPA es lo habitual con Spring Boot es una inferencia: no he encontrado datos que lo midan (ver notas).
- **lacre** usa Spring Data JDBC sin JPA, y `JdbcClient` con SQL explícito para las lecturas. Lo dicen su `pom.xml` y su `docs/documentacion.md`; no he leído su código.
- **Versiones a 14-12-2026** (ver notas):
  - Spring Boot 4.2.0, del 19-11-2026, gestiona Hibernate 7.4.15, Spring Data JPA 4.2.0, Spring Framework 7.1.0, jOOQ 3.21.9, Flyway 12.11.0 y Testcontainers 2.0.5.
  - PostgreSQL 19.0 salió el 19-11-2026. La 18 va por la 18.7.
- En el equipo todavía no hay JDK ni motor de contenedores (ADR-001, «Pendiente»).

¿Con qué acceden a PostgreSQL los módulos de huella?

## Factores de la decisión

- **Control del SQL en la emisión:** qué bloqueo se pide, en qué orden y con cuántas sentencias.
- **Registros solo de inserción:** que no exista ningún camino que intente modificarlos.
- **Encaje con el ADR-004:** un solo gestor de transacciones, una conexión por transacción y nada que lea datos sin pasar por la base de datos.
- **Uso habitual:** lo que se espera encontrar en un proyecto con Spring Boot.
- **Curva de aprendizaje:** pocas herramientas y bien documentadas.
- **Coste en el build y en el CI:** compilar no debería necesitar Docker.

## Opciones consideradas

- **A. Spring Data JPA (Hibernate 7.4) para todo**, con `@Lock` y consultas nativas donde haga falta.
- **B. jOOQ 3.21, edición open source, para todo**, con el código generado a partir del esquema.
- **C. Mixto con JdbcClient:** Spring Data JPA para el CRUD, y `JdbcClient` con SQL explícito para la numeración, la cadena, los registros y el *outbox*.
- **D. Mixto con jOOQ:** Spring Data JPA para el CRUD y jOOQ para el camino crítico.
- **E. Spring Data JDBC y JdbcClient**, como lacre.

## Decisión

Opción elegida: **C, Spring Data JPA para el CRUD y `JdbcClient` para el camino crítico**, porque el SQL que importa (bloqueos, numeración y solo inserción) queda escrito tal como se ejecuta, el resto usa la herramienta más habitual de Spring Boot, y ninguna de las dos genera código en el build.

- **Spring Data JPA** en `empresas`, `catalogo` y `facturacion`: entidades, repositorios y consultas de lectura.
- **`JdbcClient`**, con SQL escrito a mano, solo en:
  - el contador de la serie: una sola sentencia que lo incrementa y devuelve el número (ADR-005);
  - la cabeza de la cadena: `SELECT … FOR UPDATE` (M2);
  - los registros: solo `INSERT` y `SELECT`, sin entidad JPA (M2);
  - el *outbox*: `SELECT … FOR UPDATE SKIP LOCKED` (M3).
- **Un solo gestor de transacciones**, el `JpaTransactionManager`. Dentro de una transacción, Spring da al código JDBC la misma conexión que usa JPA (Javadoc de Spring Framework 7.1.0). Así la empresa que fija el ADR-004 vale para los dos.
- **`flush()` antes de mezclar.** Si una sentencia de `JdbcClient` depende de una entidad nueva (por ejemplo, el registro que apunta a la factura), antes se vacía la sesión de JPA. Hibernate solo vacía sola la sesión antes de las consultas que pasan por él, y `JdbcClient` no pasa (deducido de su documentación; lo comprueba el prototipo).
- **Configuración de JPA:**
  - `spring.jpa.open-in-view=false`. En Spring Boot 4.2.0 viene activado y avisa en el log. Con él, la carga perezosa lanza consultas fuera de la transacción, sin empresa fijada (ADR-004).
  - Sin caché de segundo nivel, porque daría datos sin pasar por la RLS.
  - El esquema lo crea Flyway. Hibernate solo lo valida.
- **Una regla escrita y vigilada:** `JdbcClient` solo aparece en los paquetes de la numeración, la cadena, los registros y el *outbox*. Lo comprueba un test de ArchUnit.

Ejemplo de la numeración (ilustrativo; el algoritmo lo fija el ADR-005):

```sql
-- Dentro de la transacción de emisión, después de bloquear la cabeza de la cadena
UPDATE serie
   SET ultimo_numero = ultimo_numero + 1
 WHERE id = :serie          -- la empresa la añade la RLS (ADR-004)
RETURNING ultimo_numero;
```

### Consecuencias

- Bien, porque el bloqueo y la numeración se leen en el código igual que llegan a PostgreSQL. Con JPA el SQL lo decide el dialecto: Hibernate 7.4 traduce `PESSIMISTIC_WRITE` a `FOR NO KEY UPDATE` en PostgreSQL, no a `FOR UPDATE`.
- Bien, porque el contador se incrementa y se lee en una sola sentencia, y el bloqueo de esa fila dura hasta el final de la transacción.
- Bien, porque los registros no tienen entidad. No hay *dirty checking* ni un `@Immutable` que ignore los cambios en silencio: el único camino es el `INSERT`.
- Bien, porque JPA y Hibernate son lo que se usa por defecto con Spring Boot, y huella no repite el acceso a datos de lacre.
- Bien, porque compilar no necesita Docker. Solo lo necesitan los tests, que ya lo usan para Testcontainers.
- Mal, porque hay dos formas de acceder a los datos y hay que saber cuál toca en cada sitio. Lo mitigan la regla de arriba y su test.
- Mal, porque mezclar las dos obliga a vaciar la sesión de JPA a mano antes de ciertas sentencias. Un olvido da un error de clave ajena, no un dato mal guardado, y los tests de la emisión lo ven.
- Mal, porque el SQL de `JdbcClient` no se comprueba al compilar. Los errores salen en los tests contra PostgreSQL real.
- Mal, porque JPA tiene trampas que hay que aprender: la carga perezosa, las consultas N+1 y el `merge` de entidades sueltas.
- Pendiente: el ADR-005 (algoritmo de la numeración) y el ADR-007 (permisos y triggers del registro) se apoyan en esta decisión.

### Confirmación

**El prototipo de la numeración** es la primera tarea del M1, antes de escribir los módulos:

- Un esquema mínimo con Flyway: empresa, serie con su contador, una tabla que hace de cabeza de cadena y factura.
- La RLS del ADR-004 activa, y la aplicación conectada con su propio rol, no con el usuario por defecto del contenedor.
- Dos variantes del servicio «emitir»:
  - **A:** solo JPA, con `@Lock(PESSIMISTIC_WRITE)` sobre la cabeza y sobre el contador;
  - **C:** JPA para la factura y `JdbcClient` para la cabeza y el contador.
- Los tres tests de concurrencia del M1, con Testcontainers, contra las dos variantes y diez veces seguidas:
  - 50 hilos y 1000 facturas en una serie;
  - dos series de la misma empresa a la vez;
  - dos empresas a la vez: con la cabeza de la empresa A bloqueada, la B emite sin esperar.
- Un test que comprueba, dentro de una transacción, que JPA y `JdbcClient` ven la misma empresa fijada y las mismas filas sin confirmar.

**Criterio:**

- Una variante que falla un test queda descartada.
- C se confirma si pasa todos los tests y el log de SQL de una emisión muestra este orden: fijar la empresa, bloquear la cabeza, actualizar el contador e insertar la factura.
- Si C falla y A pasa, se escribe un ADR que sustituya a este por A.
- Se anotan, para las dos variantes, las sentencias por emisión y el tiempo de las 1000 facturas. Informan, pero no deciden.
- Cuando el prototipo pase, este ADR pasa a «aceptada» con los resultados.

### Resultado del prototipo (28-12-2026)

Las dos variantes pasan los mismos 28 tests, con las pruebas de 1000 facturas repetidas diez veces. **C se confirma**: pasa todo y el log de PostgreSQL muestra el orden pedido.

| | A, solo JPA | C, JPA y `JdbcClient` |
|---|---|---|
| Sentencias por emisión, con `BEGIN` y `COMMIT` | 7 | 6 |
| 1000 facturas con 50 hilos, mediana de 10 | 751 ms | 574 ms |
| Mínimo y máximo | 725 y 809 ms | 531 y 715 ms |

- **Dónde se midió:** un *runner* `ubuntu-latest` de GitHub Actions, con PostgreSQL 19 en un contenedor, un pool de 10 conexiones y el registro de todas las sentencias activado ([ejecución 52334644395](https://github.com/LucasPrezFdez/huella/actions/runs/52334644395), commit `ec61883`).
- **Límites:** una sola ejecución, y A corrió primero, con la JVM más fría. Los tiempos informan, no deciden.
- **Un tropiezo de A que C no tiene:** el `INSERT` del contador lleva los valores del momento del `persist`. Cambiarlos después no los incluye, y la primera versión falló por eso.
- JPA y `JdbcClient` ven la misma empresa y las mismas filas sin confirmar, después de un `flush()`.

## Pros y contras de las opciones

### A. Spring Data JPA para todo

- Bien, porque es una sola herramienta y la más habitual con Spring Boot (inferencia, ver notas).
- Bien, porque `@Lock(PESSIMISTIC_WRITE)` da un bloqueo de fila sin escribir SQL.
- Mal, porque el SQL lo decide el dialecto (`FOR NO KEY UPDATE` en Hibernate 7.4), y el `UPDATE` del contador sale al vaciar la sesión, no donde se escribe.
- Mal, porque `UPDATE … RETURNING` no está en JPQL. Haría falta una consulta nativa, que también es SQL a mano. Si HQL lo admite en Hibernate 7.4: sin verificar.
- Mal, porque un registro como entidad `@Immutable` ignora los cambios en silencio: «Hibernate will skip any modification».

### B. jOOQ para todo

- Bien, porque el SQL es explícito y tipado. `FOR UPDATE`, `RETURNING` y `SKIP LOCKED` están en su API, y un error en una columna sale al compilar.
- Bien, porque la edición open source tiene licencia Apache 2.0.
- Mal, porque la edición open source solo soporta la última versión de cada base de datos. jOOQ 3.21 pide PostgreSQL 18 o posterior, y su matriz todavía no nombra la 19 (sin verificar). Las versiones anteriores son de las ediciones de pago.
- Mal, porque generar el código necesita una base de datos en el build. O se levanta PostgreSQL con Testcontainers y Flyway en cada `mvnw compile` (el plugin de Testcontainers para esto va por la 0.0.5), o se usa el `DDLDatabase`, que simula el esquema en H2 y no entiende todo el DDL de PostgreSQL.
- Mal, porque sus *Policies* (filtrar por empresa en el cliente) solo están en las ediciones de pago.
- Mal, porque ninguna oferta lo pide, y es otra API que aprender además de Spring Data.

### C. JPA y JdbcClient

- Bien y mal, por lo dicho en la Decisión.

### D. JPA y jOOQ

- Bien, porque el camino crítico quedaría tipado.
- Mal, porque paga todo el coste de B (generar código, Docker al compilar, la versión de PostgreSQL) por cuatro o cinco sentencias.

### E. Spring Data JDBC y JdbcClient

- Bien, porque no hay sesión, ni carga perezosa, ni *dirty checking*. Encaja con los registros inmutables.
- Bien, porque a lacre le funciona con el mismo stack.
- Mal, porque sería el mismo acceso a datos que lacre, y huella ya comparte con él todo el stack.
- Mal, porque no enseña JPA ni Hibernate, que es lo que se encuentra en la mayoría de proyectos con Spring Boot (inferencia, sin datos).

## Más información

- [`plan.md`](../plan.md): criterios de cierre del M1.
- [`propuesta.md`](../propuesta.md): «Retos técnicos» 1 y 2, y la fila «Acceso a datos» del stack.
- Anexos del M0: [`m0/04-05-multiempresa-y-fiscal.md`](../m0/04-05-multiempresa-y-fiscal.md) (§A.4), [`m0/06-soluciones-existentes.md`](../m0/06-soluciones-existentes.md) (lacre) y [`m0/07-tecnologias.md`](../m0/07-tecnologias.md).
- Fuentes, versiones y dudas abiertas: [`m1/003-004-acceso-a-datos-y-aislamiento.md`](../m1/003-004-acceso-a-datos-y-aislamiento.md).
- Relacionados:
  - ADR-001 (arquitectura y stack);
  - ADR-004 (aislamiento entre empresas);
  - ADR-005 (numeración sin huecos);
  - ADR-007 (inmutabilidad de los registros);
  - ADR-009 (*outbox*).
