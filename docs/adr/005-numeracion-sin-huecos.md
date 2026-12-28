# ADR-005 · Numeración sin huecos: un contador por serie y año que se incrementa en la transacción que emite, con el año en la serie y la cadena siempre bloqueada antes

- **Estado:** propuesta. Con los resultados de abajo, se acepta al fusionar el PR #36
- **Fecha:** 14-12-2026, al empezar el M1
- **Deciden:** el usuario y el asistente

## Contexto y problema

huella numera las facturas al emitirlas. El M1 tiene que demostrar que no quedan huecos ni números repetidos con muchas emisiones a la vez ([`plan.md`](../plan.md), criterios del M1). Lo que dicen la norma, la AEAT y PostgreSQL:

- **Reglamento de facturación** (RD 1619/2012, [BOE-A-2012-14696](https://www.boe.es/buscar/act.php?id=BOE-A-2012-14696#a6), art. 6.1.a, en vigor desde el 01-01-2015):
  - «La numeración de las facturas dentro de cada serie será correlativa».
  - Se permiten series separadas «cuando existan razones que lo justifiquen», por ejemplo varios establecimientos u operaciones de distinta naturaleza.
  - Las rectificativas van «en todo caso» en series específicas (6.1.a, 2.º).
  - Para las simplificadas, el art. 7.1.a dice lo mismo. Y si en un mismo año natural se expiden completas y simplificadas, van en series separadas.
- **El número sigue a la fecha de expedición.** La DGT, en la consulta vinculante V0333-22: «la factura debe tener una numeración que se corresponda a la fecha de su emisión». Lo relevante es la fecha de expedición, no la de la operación. Leída en una reproducción de un tercero.
- **Huecos.** El reglamento no los nombra. La DGT admite un salto como excepción: «cuando dicha circunstancia quede debidamente acreditada y justificada, y la misma no dificulte la comprobación por la Administración tributaria» (V2517-09, citada en V0141-20). Un hueco no es ilegal por sí mismo, pero hay que justificarlo. Un programa que deja un hueco con cada error obliga a justificarlos todos.
- **No se reutiliza un número.** FAQ de desarrolladores v1.4, nº 5: «ya NO es posible reutilizar la numeración de ninguna factura expedida, aunque sean facturas expedidas "de prueba"». La AEAT identifica cada registro por emisor, número y serie, y fecha de expedición, y rechaza el repetido (3000).
- **VERI\*FACTU no comprueba la correlación.**
  - Ningún código de `errores.properties` lo hace. De `NumSerieFactura` solo se valida el contenido: 1104 (valor incorrecto) y 1130 (caracteres no permitidos).
  - Las validaciones v1.2.2 (§3.1.3) solo piden ASCII del 32 al 126, sin `"`, `'`, `<` ni `>`.
  - La «trazabilidad» de la orden se refiere a la cadena de registros, no a los números: «que no hay "huecos" o "saltos" en la secuencia de generación de los registros de facturación» ([FAQ web de la AEAT](https://sede.agenciatributaria.gob.es/Sede/iva/sistemas-informaticos-facturacion-verifactu/preguntas-frecuentes/caracteristicas-requisitos-sif-trazabilidad.html), actualizada el 10-12-2026).
  - O sea: los 0 huecos los pide el reglamento de facturación, no la AEAT. Solo los comprueban nuestros tests.
- **El cambio de año.** La misma FAQ web: «Es práctica habitual […] "cambiar" la numeración de sus facturas con el cambio de año, ya que suelen incluir dicho año dentro de la propia numeración», y eso «no afecta en nada a la trazabilidad». La DGT, en V0141-20: «nada impide que […] se inicie una nueva serie específica» si mejora la organización y ayuda a la comprobación. No hay obligación de reiniciar ni prohibición.
- **Las secuencias de PostgreSQL dejan huecos.** Su documentación: el valor de `nextval` «is not reclaimed for re-use if the calling transaction later aborts», y por eso las secuencias «cannot be used to obtain "gapless" sequences».
- **La cadena del M2.** Todas las series de una empresa comparten una cadena de registros, y generar un registro exige bloquear la cabeza de esa cadena ([`m0/04-05-multiempresa-y-fiscal.md`](../m0/04-05-multiempresa-y-fiscal.md) §A.4). Ese bloqueo serializa las emisiones de cada empresa.
- **El acceso a datos** ya está propuesto: SQL explícito con `JdbcClient` para la numeración, y RLS con la empresa fijada en cada transacción ([ADR-003](003-acceso-a-datos.md) y [ADR-004](004-aislamiento-entre-empresas.md), propuestas).

¿Cómo se asigna el número para que no haya huecos ni repetidos con muchas emisiones a la vez, cómo se organizan las series de un año a otro y cómo encaja con el bloqueo de la cadena del M2?

## Factores de la decisión

- **Cumplir los arts. 6.1.a y 7.1.a sin tener que justificar huecos.**
- **0 huecos también cuando falla una emisión:** un error de validación, una caída o un interbloqueo no pueden gastar un número.
- **Las empresas no comparten nada:** ningún bloqueo, secuencia ni fila global.
- **El M2 no obliga a rehacer el M1:** el orden de los bloqueos se fija ya.
- **Fácil de explicar y de probar** con Testcontainers.

## Opciones consideradas

Para asignar el número:

- **A.** Una secuencia de PostgreSQL por serie.
- **B.** `MAX(numero) + 1`, con un índice único y reintentos.
- **C.** Un contador por serie que se incrementa con `UPDATE … RETURNING` en la transacción que emite.
- **D.** El mismo contador, pero con `SELECT … FOR UPDATE` y después `UPDATE`.
- **E.** Un bloqueo consultivo (`pg_advisory_xact_lock`) por serie.
- **F.** El contador con bloqueo optimista (columna de versión) y reintentos.

Para las series de un año a otro:

- **S1.** Una serie sin año, con numeración continua para siempre.
- **S2.** El año dentro de la serie (`F-2026`), que empieza en 1 cada año.
- **S3.** Una serie sin año que vuelve a 1 cada año, así que el mismo número se repite en años distintos.

## Decisión

Opción elegida: **C con S2: un contador por serie y año, incrementado con una sola sentencia (`INSERT … ON CONFLICT DO UPDATE … RETURNING`, la forma de C que además crea la fila del año) en la misma transacción que crea la factura, y el año dentro de la serie**, porque es la única opción que no deja huecos aunque la transacción falle, no necesita reintentos con 50 hilos y solo bloquea la serie. Con el año en la serie, un número no se repite nunca y se sigue la práctica que describe la AEAT.

- **Cuándo se numera:**
  - Un borrador no tiene número. Se puede cambiar o descartar sin dejar hueco.
  - Descartar un borrador lo marca como descartado, no lo borra. Es por prudencia: la FAQ nº 5 obliga a conservar los registros de las facturas proforma, y un borrador se les parece. Ninguna fuente habla de borradores.
  - El número y la fecha de expedición se asignan en la transacción que emite. Ni antes ni después.
  - Un número emitido no se reutiliza nunca. La factura anulada conserva el suyo (FAQ nº 5). El contador solo sube.
- **El contador:**
  - Una fila por empresa, serie y año (`contador_serie`), con el último número y la última fecha de expedición. Lleva `empresa_id` y la política de RLS del ADR-004, como cualquier tabla de empresa.
  - Una sola sentencia crea la fila del año, si no existe, o la incrementa. PostgreSQL garantiza «an atomic INSERT or UPDATE outcome […] even under high concurrency». Concreta el ejemplo del ADR-003, que ponía el contador en la propia serie.

    ```sql
    -- En la transacción que emite (READ COMMITTED), con la empresa ya fijada (ADR-004).
    INSERT INTO contador_serie AS c (empresa_id, serie_id, anio, ultimo, ultima_fecha)
    VALUES (:empresa, :serie, :anio, 1, :hoy)
    ON CONFLICT (empresa_id, serie_id, anio) DO UPDATE
       SET ultimo = c.ultimo + 1, ultima_fecha = EXCLUDED.ultima_fecha
     WHERE c.ultima_fecha <= EXCLUDED.ultima_fecha
    RETURNING ultimo;   -- sin fila: la fecha es anterior a la última emitida
    ```

  - La emisión va en **READ COMMITTED**, el nivel por defecto de PostgreSQL. La segunda emisión de la serie espera a que la primera termine y después incrementa la fila ya actualizada, sin error ni reintento. En REPEATABLE READ fallaría con «could not serialize access due to concurrent update».
  - Si la transacción falla después de tomar el número, se deshace todo, también el incremento. No queda hueco.
  - Las validaciones y los cálculos (ADR-006) se hacen antes de tomar el contador, para que el bloqueo dure poco. Dentro del bloqueo no se llama a nada externo: el envío a la AEAT va por el *outbox* (M3).
  - Red de seguridad: claves únicas `(empresa_id, num_serie_factura)` y `(empresa_id, serie_id, anio, numero)`.
- **La fecha de expedición:**
  - La pone el sistema, no el usuario: la fecha de hoy en `Europe/Madrid`, con un `Clock` inyectado. La fecha de la operación sí se puede indicar si es distinta (art. 6.1.i).
  - El `WHERE` del contador impide que una factura lleve una fecha anterior a la última de su serie. Así se cumple V0333-22.
  - Si el contador no devuelve fila, se lee otra vez el reloj y se repite, ya con la fila bloqueada. Eso resuelve dos emisiones que se cruzan a medianoche. Si sigue sin devolver fila, el reloj ha retrocedido de verdad y la emisión falla.
- **Las series:**
  - El usuario crea una serie con un código corto y un tipo. El año lo añade el sistema. El número completo es `<código>-<año>-<número con 6 cifras>`, por ejemplo `F-2026-000001`. Si pasa de 999 999, sigue creciendo.
  - El código solo admite letras mayúsculas sin Ñ y cifras, de 1 a 10. Así el número cabe en los 60 caracteres de `NumSerieFactura`, no tiene caracteres prohibidos (1130) y no hay que codificarlo en la URL del QR, donde el `&` sí habría que codificarlo.
  - El año es el de la fecha de expedición. Una operación de diciembre facturada en enero va a la serie del año nuevo, con la fecha de operación de diciembre.
  - Se guardan el número como entero y el texto completo. El texto es el que irá al XML, a la huella y al QR.
  - Tipos de serie, y cada factura se valida contra el suyo:
    - ordinaria (F1);
    - simplificada (F2);
    - rectificativa (R1 y R4);
    - rectificativa de simplificadas (R5);
    - de pruebas, con el prefijo `PRU` (FAQ nº 10).

    R5 va aparte de R1 y R4 porque es una simplificada y el art. 7.1.a separa en cada año natural las simplificadas de las completas. Es una interpretación nuestra: ninguna fuente lo dice.
- **Encaje con el bloqueo de la cadena:**
  - Desde el M1, la transacción que emite bloquea primero la cabeza de la cadena de la empresa (`SELECT … FOR UPDATE`, ADR-013) y después el contador.
  - **El orden es fijo para todo el código:** 1) la cabeza de la cadena; 2) el contador de la serie; 3) las filas de facturas ya emitidas, como la rectificada. Nadie pide un bloqueo de un nivel anterior cuando ya tiene uno posterior. Es la regla de la documentación de PostgreSQL contra los interbloqueos: «acquire locks on multiple objects in a consistent order».
  - Con la cabeza bloqueada, las emisiones de una empresa van de una en una, también en series distintas. El contador ya no compite, pero sigue numerando.
  - Una anulación (M2) no consume número: bloquea la cabeza de la cadena y, si hace falta, la factura.
  - Dos empresas no comparten ninguna fila bloqueada: ni contador, ni cabeza de cadena, ni secuencia, ni bloqueo de tabla. Por eso no se esperan.
  - Aunque no se esperan interbloqueos, la emisión entera se reintenta una vez si PostgreSQL devuelve interbloqueo (40P01) o error de serialización (40001). El reintento vuelve a numerar y no deja hueco, porque el primer intento se deshizo.

### Consecuencias

- Bien, porque no hay huecos ni por errores ni por caídas: el número y la factura se confirman o se deshacen juntos.
- Bien, porque las emisiones concurrentes de una serie esperan en cola, sin errores ni reintentos.
- Bien, porque dos empresas nunca se esperan, y el M2 no cambia los bloqueos: la cabeza de la cadena se bloquea desde el M1.
- Bien, porque con el año en la serie `NumSerieFactura` no se repite nunca para un emisor.
- Bien, porque el número y la fecha de expedición avanzan juntos, como pide V0333-22.
- Mal, porque las emisiones de una serie van de una en una mientras dura la transacción, y también las de toda la empresa, por el bloqueo de la cabeza. Para una pyme sobra; el test de 50 hilos lo mide.
- Mal, porque cada emisión reescribe la misma fila, que deja versiones muertas hasta que pasa el *vacuum*. A este volumen no importa.
- Mal, porque no se pueden emitir facturas con una fecha de expedición atrasada. Es a propósito.
- Mal, porque es más estricto que la norma: la DGT admite huecos justificados. Es justo lo que el proyecto quiere demostrar.
- Pendiente: el prototipo de la numeración del ADR-003 implementa esta sentencia y comprueba con la RLS del ADR-004 el `INSERT … ON CONFLICT DO UPDATE`. La documentación de PostgreSQL dice que una política `FOR ALL` se aplica a sus tres partes: inserción, actualización y `RETURNING`.
- Pendiente: el ADR-013 fija la cabeza de la cadena y los reinicios de la demo. Respeta el orden de bloqueos de este ADR. Si los reinicios exigen un sufijo por instalación en la serie ([`m0/04-05`](../m0/04-05-multiempresa-y-fiscal.md) §A.4, punto 7), se decide allí.
- Pendiente: leer las contestaciones de V2645-16 (números que se repiten en el mismo año) y V3637-13 (números que se saltan en un TPV). Solo he verificado sus hechos y su pregunta.
- Pendiente: la zona horaria de la fecha de expedición por empresa. Canarias está fuera de la v1.

### Resultado (28-12-2026)

Los tests de abajo pasan contra el servicio real, en `EmisionTest` y `FacturasApiTest`: 50 hilos y 1000 facturas, tres repeticiones, sin huecos ni repetidos, también con 100 emisiones que fallan con el número ya tomado. El prototipo se ha borrado. Al escribirlo se concretó esto:

- **La cabeza de la cadena** se bloquea con `INSERT … ON CONFLICT DO UPDATE` en vez de `SELECT … FOR UPDATE`: bloquea igual y crea la fila la primera vez.
- **El borrador** se bloquea entre la cabeza de la cadena y el contador. Quien cambia o descarta un borrador solo bloquea el borrador, así que no hay ciclos.
- **Dos personas con el mismo borrador:** cada cambio y cada emisión lleva la versión que se estaba viendo. Si no es la última, responde 409 y no toca nada. Emitir dos veces el mismo borrador da una sola factura.
- **El reloj hacia atrás** se compara con la última fecha de la serie en cualquier año. Con el contador de un solo año, volver del 2 de enero al 31 de diciembre habría colado una factura.
- **Una factura emitida** tampoco se puede cambiar con SQL desde el usuario de la aplicación: lo impide un trigger.

### Confirmación

Tests con Testcontainers, contra PostgreSQL real:

- **50 hilos emiten 1000 facturas en la misma serie.** Al final, `count(*) = max(numero) = count(DISTINCT numero) = 1000` para esa serie y ese año.
- **Lo mismo con fallos inyectados:** una de cada diez emisiones lanza una excepción después de tomar el número. Sigue sin haber huecos. Es lo que una secuencia no aguanta.
- **Dos series de la misma empresa a la vez:** cada una va de 1 a n, sin huecos ni repetidos.
- **Dos empresas sin esperarse:** una transacción de la empresa A toma su contador y no confirma. La empresa B emite con `SET LOCAL lock_timeout = '1s'` y termina bien. Se repite con la cabeza de la cadena.
- **Cambio de año** con el reloj simulado: la última de 2026 es `F-2026-…` y la primera de 2027 es `F-2027-000001`.
- **Reloj hacia atrás:** si el reloj retrocede un día, la emisión falla y no consume número.
- **Anular no libera el número:** después de anular, la siguiente factura lleva el número siguiente.
- **Borradores:** un borrador descartado no consume número.
- **Aislamiento:** la emisión se ejecuta en READ COMMITTED; un test lo comprueba con `SHOW transaction_isolation`.

## Pros y contras de las opciones

### A. Secuencia de PostgreSQL

- Bien, porque es lo más rápido y no bloquea.
- Mal, porque deja huecos con cada transacción deshecha o cada caída, y también con un `INSERT … ON CONFLICT` que llama a `nextval` antes de detectar el conflicto. Su documentación lo descarta para numeración sin huecos.

### B. `MAX(numero) + 1` con índice único

- Bien, porque no necesita tabla de contadores.
- Mal, porque con 50 hilos muchas transacciones leen el mismo máximo y chocan en el índice: reintentos en cascada. Para evitarlo habría que bloquear algo, y entonces es la opción C con más trabajo.

### C. Contador con `UPDATE … RETURNING`

- Bien, porque es una sola sentencia, bloquea la fila hasta el final de la transacción y se deshace con ella.
- Bien, porque en READ COMMITTED la espera se resuelve sola: «the second updater […] will attempt to apply its operation to the updated version of the row».
- Mal, porque serializa las emisiones de cada serie.

### D. `SELECT … FOR UPDATE` y después `UPDATE`

- Bien, porque bloquea igual que C y deja leer y comprobar antes de actualizar.
- Mal, porque son dos sentencias donde basta una. Las comprobaciones caben en el `WHERE` del contador.

### E. Bloqueo consultivo

- Bien, porque es rápido y no necesita filas. lacre usa cerrojos consultivos ([`m0/06`](../m0/06-soluciones-existentes.md) §4).
- Mal, porque la base no obliga a usarlos («the system does not enforce their use»). La clave es un número que hay que inventar, puede chocar entre empresas si sale de un *hash* y no se ve en el modelo de datos.
- Mal, porque los de sesión no respetan las transacciones, y aun así hace falta guardar el último número en algún sitio.

### F. Bloqueo optimista

- Bien, porque no bloquea.
- Mal, porque con 50 hilos en la misma serie casi todas las transacciones chocan y se reintentan.

### S1. Serie continua para siempre

- Bien, porque es lo más simple y un número no se repite.
- Mal, porque no es lo habitual (FAQ web de la AEAT) y los números crecen sin fin. La serie de pruebas que sugiere la propia AEAT ya lleva el año: «PRU 25 XXXX» (FAQ nº 10; que el 25 es el año es una interpretación nuestra).

### S2. El año dentro de la serie

- Bien, porque es la práctica que describe la AEAT, la DGT no la impide (V0141-20) y `NumSerieFactura` no se repite nunca.
- Bien, porque el año sale de la fecha de expedición, que es la fecha que manda en la correlación (V0333-22).
- Mal, porque hay una fila de contador por serie y año, y el número es más largo.

### S3. Serie sin año que vuelve a 1

- Mal, porque `F-1` se repetiría en 2026 y en 2027. La AEAT no lo rechazaría, porque la fecha distingue el registro, pero una búsqueda o una rectificativa por número sería ambigua.
- Mal, porque la Directiva del IVA pide «un número secuencial, basado en una o varias series, que identifique la factura de forma única» (art. 226.2, citado en V0333-22).

## Más información

- Normativa:
  - [RD 1619/2012, arts. 6, 7 y 15 (BOE-A-2012-14696)](https://www.boe.es/buscar/act.php?id=BOE-A-2012-14696);
  - [Orden HAC/1177/2024 (BOE-A-2024-22138)](https://www.boe.es/buscar/act.php?id=BOE-A-2024-22138), por la cadena de registros de cada empresa.
- Doctrina: DGT V0333-22, V0141-20, V2517-09, V2645-16 y V3637-13. FAQ de desarrolladores v1.4, nº 5 y nº 10. FAQ web de trazabilidad. Las URL, las citas y qué está verificado están en [`m1/005-006-numeracion-y-redondeo.md`](../m1/005-006-numeracion-y-redondeo.md).
- PostgreSQL: [secuencias](https://www.postgresql.org/docs/current/functions-sequence.html), [`INSERT … ON CONFLICT`](https://www.postgresql.org/docs/current/sql-insert.html), [aislamiento](https://www.postgresql.org/docs/current/transaction-iso.html), [bloqueos e interbloqueos](https://www.postgresql.org/docs/current/explicit-locking.html) y [políticas de RLS](https://www.postgresql.org/docs/current/sql-createpolicy.html).
- Proyecto: [`plan.md`](../plan.md) (criterios del M1), [`propuesta.md`](../propuesta.md) (reto 1), [`m0/04-05-multiempresa-y-fiscal.md`](../m0/04-05-multiempresa-y-fiscal.md) (§A.4 y §B.8) y [`m0/06-soluciones-existentes.md`](../m0/06-soluciones-existentes.md) (§2.8).
- Relacionados:
  - ADR-003 (acceso a datos: `JdbcClient` para la numeración);
  - ADR-004 (RLS);
  - ADR-006 (redondeo: los cálculos se hacen antes de tomar el contador);
  - ADR-013 (cadena por empresa y reinicios de la demo).
