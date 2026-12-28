# M1 · Fuentes y dudas abiertas del ADR-005 y el ADR-006

> Anexo del M1, escrito el 14-12-2026 al redactar como propuesta el [ADR-005](../adr/005-numeracion-sin-huecos.md) (numeración sin huecos) y el [ADR-006](../adr/006-redondeo-de-importes.md) (redondeo de importes).

Fecha: 14-12-2026. Etiquetas:

- **Verificado:** abrí y leí la fuente primaria.
- **Reproducción:** leí el texto completo en la web de un tercero, no en la fuente oficial.
- **Solo hechos:** en el buscador oficial de la DGT comprobé el número, los hechos y la cuestión, pero no la contestación.
- **Sin verificar:** sale de una búsqueda o de un razonamiento mío.

Las descargas de trabajo estaban en `<trabajo>\descargas\`, que no se conserva.

## 1. Normativa (BOE)

### RD 1619/2012, Reglamento de facturación ([BOE-A-2012-14696](https://www.boe.es/buscar/act.php?id=BOE-A-2012-14696))

**Verificado** en el texto consolidado («Última actualización publicada el 31/03/2026»).

- Art. 6.1.a, redacción del RD 1073/2014, en vigor desde el 01-01-2015:
  - «La numeración de las facturas dentro de cada serie será correlativa.»
  - «Se podrán expedir facturas mediante series separadas cuando existan razones que lo justifiquen».
  - «será obligatoria, en todo caso, la expedición en series específicas de las facturas siguientes: […] 2.º Las rectificativas.»
- Art. 7.1.a (simplificadas): «Cuando el empresario o profesional expida facturas conforme a este artículo y al artículo 6 […] en un mismo año natural, será obligatoria la expedición mediante series separadas de unas y otras.» Las rectificativas simplificadas aparecen entre las series que «se podrán» separar (7.1.a, 4.º).
- Art. 6.1.f: «incluyendo el precio unitario sin Impuesto de dichas operaciones, así como cualquier descuento o rebaja que no esté incluido en dicho precio unitario».
- Art. 6.1.h: «La cuota tributaria que, en su caso, se repercuta, que deberá consignarse por separado.»
- Art. 6.2.c: base por separado «Cuando se comprendan operaciones sujetas a diferentes tipos».
- Art. 15.5: los importes de la rectificativa se pueden dar «indicando directamente el importe de la rectificación, con independencia de su signo».
- Art. 12.1: la cuota se expresa en euros.
- **No hay ninguna regla de redondeo:** «redonde» y «céntimo» no aparecen en el texto.

### Ley 46/1998, sobre introducción del euro ([BOE-A-1998-29216](https://www.boe.es/buscar/act.php?id=BOE-A-1998-29216#a11))

**Verificado.** Texto consolidado «Última actualización publicada el 18/11/2020». El art. 11 tiene la redacción publicada el 05/06/2001 (la Ley 9/2001, [BOE-A-2001-10565](https://www.boe.es/buscar/doc.php?id=BOE-A-2001-10565), añadió los apartados Tres y Cuatro).

- Uno: «cuando se lleve a cabo una operación de redondeo después de una conversión a la unidad euro, deberán redondearse por exceso o por defecto al céntimo más próximo. […] En caso de que al aplicar el tipo de conversión se obtenga una cantidad cuya última cifra sea exactamente la mitad de un céntimo […], el redondeo se efectuará a la cifra superior.»
- Dos: «En ningún caso podrá modificarse el importe a pagar, liquidar o contabilizar como saldo final, como consecuencia de redondeos practicados en operaciones intermedias.»
- Cuatro: los precios y «cantidades unitarias» convertidos «se tomarán con seis cifras decimales».
- **Ojo:** regula la conversión de pesetas a euros. El ADR-006 lo usa por analogía, como el TEAC.

### Reglamento del IRPF ([BOE-A-2007-6820](https://www.boe.es/buscar/act.php?id=BOE-A-2007-6820))

**Verificado** (actualizado el 25/11/2026). Art. 95.1: «se aplicará el tipo de retención del 15 por ciento sobre los ingresos íntegros satisfechos», y del 7 % el año de inicio y los dos siguientes.

### Directiva 2006/112/CE, art. 226.2 ([EUR-Lex](https://eur-lex.europa.eu/legal-content/ES/TXT/?uri=CELEX:32006L0112))

**Reproducción:** citada dentro de la consulta V0333-22. EUR-Lex devolvió una página de comprobación y no la pude leer. Texto citado: «un número secuencial, basado en una o varias series, que identifique la factura de forma única».

## 2. Dirección General de Tributos

El buscador oficial es [petete.tributos.hacienda.gob.es/consultas](https://petete.tributos.hacienda.gob.es/consultas/). Desde aquí devuelve el número, los hechos y la cuestión, pero la contestación solo se abre en el navegador, con su sesión. No he intentado saltarme eso. Cada consulta se abre con `https://petete.tributos.hacienda.gob.es/consultas/?num_consulta=<número>`.

### Numeración

| Consulta | Estado | Qué confirma |
|---|---|---|
| **V0333-22**, 21-02-2022 | Solo hechos y **reproducción** ([fiscal-impuestos.com, NFC082218](https://www.fiscal-impuestos.com/sites/fiscal-impuestos.com/files/NFC082218.pdf)) | «debe haber una correspondencia entre este deber de correlación y la fecha en que se emita, o lo que es lo mismo, la factura debe tener una numeración que se corresponda a la fecha de su emisión». «la fecha relevante […] será la fecha de expedición […] y no la fecha de realización de las operaciones». Cita la V2448-09 y el art. 226 de la Directiva |
| **V0141-20**, 21-01-2020 | Solo hechos y **reproducción** ([AEDAF](https://www.aedaf.es/es/documentos/descarga/47079/modificar-el-software-puede-justificar-un-cambio-de-numeracion-en-las-facturas)) | Un cambio de software provoca un salto. Citando la V2517-09: «cuando dicha circunstancia quede debidamente acreditada y justificada, y la misma no dificulte la comprobación por la Administración tributaria […] puede considerarse que el salto no altera la numeración correlativa». Y: «nada impide que por parte de la consultante se inicie una nueva serie específica, cuando dicha utilización permita una mejora en la organización administrativa» |
| **V2517-09**, 16-11-2009 (fecha según la cita de la V0141-20) | Solo hechos | Hechos: «Por un error de su sistema informático se ha producido un salto en la numeración correlativa de las facturas». Su criterio lo conozco por la cita de la V0141-20 |
| **V3637-13** | Solo hechos | Un restaurante cuyo TPV gasta un número cada vez que se abre el cajón. Cuestión: «Validez de la numeración de las facturas». **Contestación sin leer.** Una búsqueda dice que admite saltos acreditados (sin verificar) |
| **V2645-16** | Solo hechos | TPV con cuatro dígitos: «en el mismo año pueda repetirse el mismo número para distintas facturas». Cuestión: «Si la numeración de las facturas es correcta». **Contestación sin leer** |
| **V3167-15** | Solo hechos | ¿La misma serie para facturas y simplificadas? **Contestación sin leer.** Una búsqueda la resume con «En cada serie, la numeración […] deberá ser correlativa» (sin verificar) |

### Redondeo

Búsqueda en el buscador oficial con «redondeo» en la cuestión planteada (vinculantes y generales). Salen estas cuatro y una sobre la prorrata (V0761-22), que no es del caso.

| Consulta | Estado | Hechos y cuestión |
|---|---|---|
| **V2162-09** | Solo hechos | La consultante desarrolla «aplicaciones informáticas de gestión y contabilidad». Cuestión: «Redondeo de bases y cuotas del Impuesto sobre el Valor Añadido». **La más importante de leer** |
| **V1919-18**, 29-06-2018 | Solo hechos (la fecha y el art. 78 de la Ley del IVA, del [boletín del Gobierno Vasco nº 195](https://www.euskadi.eus/contenidos/informacion/boletines_tributarios_dat/es_resl_jac/adjuntos/195Buletina2018.pdf)) | Venta de carburante en estaciones de servicio. «Redondeo del importe de las bases y cuotas del Impuesto sobre el Valor Añadido» |
| **V0602-26** | Solo hechos | Una compra por Amazon Business en la que el vendedor redondeó la cuota «a la unidad superior». Cuestión: «Redondeo del importe de las cuotas devengadas» |
| **1680-02** (general, no vinculante) | Solo hechos | Precios unitarios «fijados en euros con más de dos decimales». Cuestión: «Aplicación del mecanismo de redondeo regulado en el artículo 11 de la Ley 46/1998» |

No he encontrado ninguna consulta que diga literalmente «por línea» o «por tipo». **No he inventado números:** todos salen del buscador oficial o de una reproducción con su número.

## 3. TEAC y TJUE

### TEAC, resolución de 26-11-2024, R.G. 2233/2022

**Reproducción** ([fiscal-impuestos.com](https://fiscal-impuestos.com/sites/fiscal-impuestos.com/files/RG2233.2022.pdf)). El pie dice que «respeta fielmente el suministrado de forma oficial por la Base de datos "Doctrina y Criterios de los Tribunales Económico-Administrativos (DYCTEA)"». La URL de DYCTEA que probé dio 404. No he comprobado si la resolución fija doctrina vinculante.

- «la Ley 37/1992, reguladora del Impuesto, no establece ningún método ni regla específica de redondeo».
- Sumario: con precios con IVA incluido, «lo más coherente es realizar el redondeo al final, al momento de sumar todas las cuotas devengadas de IVA».
- El método aritmético, «si el tercer decimal es igual o superior a 5, se redondea al céntimo superior», lo «admite» la Inspección, y el TEAC dice que «debe considerarse aceptable».
- Redondear unidad a unidad causó diferencias de «casi 600.000 euros».
- Cita el art. 11 de la Ley 46/1998: «resulta ilustrativo traer a colación».

### TJUE (leído solo tal como lo cita el TEAC)

- C-484/06, Koninklijke Ahold, de 10-07-2008 ([CURIA](https://curia.europa.eu/juris/liste.jsf?num=C-484/06)): sin norma de la Unión, el método lo fija cada Estado, respetando neutralidad y proporcionalidad.
- C-302/07, J D Wetherspoon, de 05-03-2009 ([CURIA](https://curia.europa.eu/juris/liste.jsf?num=C-302/07)):
  - ap. 38: el Derecho de la Unión «no se opone a la aplicación de una norma nacional que exija el redondeo al alza de las cuotas del IVA cuando la fracción […] sea igual o superior a 0,5»;
  - ap. 60: con precios sin IVA, la cuota «es idéntica, independientemente del método de redondeo aplicado».

## 4. AEAT

| Fuente | Estado | Qué confirma |
|---|---|---|
| [FAQ de desarrolladores v1.4](https://sede.agenciatributaria.gob.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/FAQs-Desarrolladores.pdf) (797.093 bytes, pie «14 de diciembre de 2026») | **Verificado** | Nº 5: «ya NO es posible reutilizar la numeración de ninguna factura expedida, aunque sean facturas expedidas "de prueba"». El registro se identifica por «(Emisor+SerieYNúmeroFactura+FechaExped.)». Hay que conservar los registros preparatorios: «resulta obligado conservar los registros de facturas proformas emitidos». Nº 10: una serie de pruebas «de tipo PRU 25 XXXX» |
| [FAQ web «Características y requisitos de los SIF: trazabilidad»](https://sede.agenciatributaria.gob.es/Sede/iva/sistemas-informaticos-facturacion-verifactu/preguntas-frecuentes/caracteristicas-requisitos-sif-trazabilidad.html) (actualizada el 10-12-2026) | **Verificado** | La trazabilidad es «que no hay "huecos" o "saltos" en la secuencia de generación de los registros de facturación». Sobre el año: «Es práctica habitual […] "cambiar" la numeración de sus facturas con el cambio de año, ya que suelen incluir dicho año dentro de la propia numeración […]. Son dos cuestiones completamente independientes» |
| [Validaciones y errores v1.2.2](https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Validaciones_Errores_Veri-Factu.pdf) (`Last-Modified` 08-04-2026) | **Verificado** | §3.1.3: `NumSerieFactura` solo admite ASCII del 32 al 126, sin `"`, `'`, `<` ni `>`. Nada sobre la correlación. §15.7: «[CuotaRepercutida] = ([BaseImponibleOimporteNoSujeto] * TipoImpositivo) / 100 +/- 10,00 euros», salvo `TipoRectificativa = "I"` o R2 y R3. §16 y §17: aviso, «no generará rechazo», con ±10,00 € |
| `m0/aeat/esquemas/errores.properties` (ISO-8859-1) | **Verificado** | 1104, 1130, 1142, 1143, 1210, 1216, 2005, 2006 y 3000. **Ningún código sobre la correlación de números** |
| `m0/aeat/esquemas/SuministroInformacion.xsd` | **Verificado** | `ImporteSgn12.2Type`: `(\+|-)?\d{1,12}(\.\d{0,2})?`. `Tipo2.2Type`: `\d{1,3}(\.\d{0,2})?`. `CuotaTotal` e `ImporteTotal` son `ImporteSgn12.2Type` |
| [Especificaciones del QR v0.5.0](https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/DetalleEspecificacTecnCodigoQRfactura.pdf) | **Verificado** | §6: `importe`, «Máximo 12 dígitos en la parte entera, y 2 dígitos en la parte decimal», con «"." (punto)». §5: plantilla `importe=NNNNNNNNN.DD`. Ejemplos: `importe=241.4`, y el `&` de la serie se codifica como `%26`. El cotejo de pruebas respondió `"importe":"241.40"` ([`m0/01`](../m0/01-entorno-de-pruebas-y-normativa.md) §A.2, pregunta 4) |
| [Manual práctico IVA 2026 (PDF)](https://sede.agenciatributaria.gob.es/static_files/Sede/Biblioteca/Manual/Practicos/IVA/Manual_IVA_2026.pdf) | **Verificado** | Repite el art. 6.1.a. «redonde» solo aparece en la prorrata y en el régimen simplificado, no en la facturación |

## 5. PostgreSQL

Documentación `current`, que el 14-12-2026 es la de PostgreSQL 19. **Verificado.**

- [Secuencias](https://www.postgresql.org/docs/current/functions-sequence.html): «the value obtained by nextval is not reclaimed for re-use if the calling transaction later aborts». «PostgreSQL sequence objects cannot be used to obtain "gapless" sequences.» También con `INSERT … ON CONFLICT` sin abortar.
- [`INSERT`](https://www.postgresql.org/docs/current/sql-insert.html): «ON CONFLICT DO UPDATE guarantees an atomic INSERT or UPDATE outcome; […] even under high concurrency». Con un `WHERE` que no se cumple, «all conflicting rows will be locked», pero la fila no se devuelve.
- [Aislamiento](https://www.postgresql.org/docs/current/transaction-iso.html):
  - READ COMMITTED: «the would-be updater will wait for the first updating transaction to commit or roll back […] the second updater proceeds with its operation using the updated version of the row»;
  - REPEATABLE READ: «could not serialize access due to concurrent update».
- [Bloqueos](https://www.postgresql.org/docs/current/explicit-locking.html):
  - `FOR UPDATE` «prevents them from being locked, modified or deleted by other transactions until the current transaction ends»;
  - interbloqueos: «acquire locks on multiple objects in a consistent order»;
  - bloqueos consultivos: «the system does not enforce their use». Los de sesión «do not honor transaction semantics».
- [`CREATE POLICY`](https://www.postgresql.org/docs/current/sql-createpolicy.html): las políticas de `UPDATE` se aplican a las cláusulas «auxiliary ON CONFLICT DO UPDATE», y las de `ALL` cuentan como el tipo que se esté aplicando.
- [Tipos numéricos](https://www.postgresql.org/docs/current/datatype-numeric.html):
  - «the system will round the value to the specified number of fractional digits»;
  - «the numeric type rounds ties away from zero, while […] real and double precision types round ties to the nearest even number»;
  - «It is especially recommended for storing monetary amounts».

## 6. Java 25

**Verificado** en la documentación de Java SE 25.

- [`RoundingMode`](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/math/RoundingMode.html):
  - `HALF_UP`: «round towards "nearest neighbor" unless both neighbors are equidistant, in which case round up». En su tabla, 2,5 da 3 y −2,5 da −3.
  - `HALF_EVEN`: «statistically minimizes cumulative error». 2,5 da 2 y −2,5 da −2.
- [`BigDecimal`](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/math/BigDecimal.html):
  - `equals` «requires both the numerical value and representation to be the same»;
  - `toPlainString()`: «without an exponent field»;
  - `toString()` usa exponente «if the scale is negative». El ejemplo de `stripTrailingZeros()`: 600.0 queda en `6E2`;
  - el constructor con `double` es «somewhat unpredictable».

## 7. Otras fuentes

- [josemmo/Verifactu-PHP#88](https://github.com/josemmo/Verifactu-PHP/issues/88) (**verificado**): base `134.50`, tipo `21.00`; «el valor es realmente 28.2449999999... no 28.245 exacto».
- Verifactu-PHP, [`BreakdownDetails.php`](https://github.com/josemmo/Verifactu-PHP/blob/main/src/Models/Records/BreakdownDetails.php) (**verificado** el 14-12-2026): importes `'/^-?\d{1,12}\.\d{2}$/'` y tipos `'/^\d{1,3}\.\d{2}$/'`. En sus issues no aparece ningún problema de huella por los decimales (búsquedas «hash», «huella», «decimal» y «decimales»: los cuatro resultados de «hash» tratan de otra cosa).
- [MDN, `Math.round`](https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Global_Objects/Math/round) (**verificado**): «If the fractional portion is exactly 0.5, the argument is rounded to the next integer in the direction of +∞»; `Math.round(-20.5)` da `-20`.
- No he leído el código de lacre (la propuesta pide no leerlo antes de escribir el propio).
- He leído las propuestas del ADR-003 y del ADR-004 de esta misma carpeta, para que la numeración encaje con `JdbcClient` y con la RLS.

## 8. Dudas abiertas

1. **Las contestaciones de la DGT sin leer:** V2162-09 y 1680-02 sobre todo (redondeo de bases y cuotas en un programa de facturación; precios unitarios con más de dos decimales), y también V1919-18, V0602-26, V2645-16, V3637-13 y V3167-15. Hay que abrirlas en el navegador.
2. **Qué texto usa la AEAT para la huella:** `12.1` o `12.10`. Sin certificado no se puede probar (ADR-002). Queda como supuesto del simulador.
3. **`TipoImpositivo` con `21.00`:** ¿pasa la validación de la lista de tipos (1124)? Verifactu-PHP lo envía así, pero no lo he comprobado en la AEAT.
4. **Signo de una cuota cero (1143):** una base de 0,02 € al 21 % da una cuota de `0.00`. No sé si la AEAT considera que `0.00` tiene «el mismo signo» que una base positiva. Solo pasa con bases de menos de 0,03 € al 21 %, de 0,05 € al 10 % o de 0,13 € al 4 %.
5. **1210 y 1216 frente a 2005 y 2006:** mismo texto, uno como rechazo y otro como aviso. Ya estaba abierta en el M0.
6. **R5 en una serie aparte de R1 y R4:** es mi lectura del último párrafo del art. 7.1.a. Si una contestación de la DGT dijera lo contrario, bastaría con unir los dos tipos de serie.
7. **«PRU 25 XXXX»:** que el 25 sea el año es una interpretación.
8. **RLS con `INSERT … ON CONFLICT DO UPDATE`:** la documentación dice que una política `FOR ALL` lo cubre. Falta probarlo en el prototipo del ADR-003.
9. **Sin ejecutar (no hay JDK):**
   - que pgjdbc devuelva un `BigDecimal` de escala 2 al leer `numeric(14,2)`;
   - que `new BigDecimal("-0.004").setScale(2, HALF_UP).toPlainString()` dé `0.00`, sin `-0.00` (lo deduzco de que `BigInteger` no tiene cero negativo);
   - la resolución del cruce de medianoche con el `WHERE` del contador (sale de la documentación de PostgreSQL).
10. **Seis cifras en el número** (`000001`): es una elección de estilo, no una norma.
11. **La zona horaria de la fecha de expedición:** `Europe/Madrid` para toda la v1. Canarias está fuera.
