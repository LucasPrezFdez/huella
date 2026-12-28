# ADR-006 · Redondeo de importes: `BigDecimal` y `HALF_UP` al céntimo, un redondeo por línea y otro por tipo de IVA, y el texto siempre con dos decimales

- **Estado:** propuesta
- **Fecha:** 14-12-2026, al empezar el M1
- **Deciden:** el usuario y el asistente

## Contexto y problema

El M1 calcula bases, cuotas de IVA, retenciones y totales. Uno de sus criterios de cierre es un test de propiedades: para cualquier factura, las líneas cuadran con las bases, las cuotas y el total ([`plan.md`](../plan.md)). Lo que se sabe:

- **Ninguna norma del IVA fija cómo se redondea.**
  - El TEAC (resolución de 26-11-2024, R.G. 2233/2022): «la Ley 37/1992, reguladora del Impuesto, no establece ningún método ni regla específica de redondeo».
  - El TJUE (C-484/06, Koninklijke Ahold, y C-302/07, J D Wetherspoon, citadas por el TEAC) deja el método a cada Estado, siempre que respete la neutralidad y la proporcionalidad.
  - El TEAC lo leí en una reproducción de un tercero.
- **La regla general en España está en la Ley 46/1998, art. 11** ([BOE-A-1998-29216](https://www.boe.es/buscar/act.php?id=BOE-A-1998-29216#a11), redacción vigente desde el 05-06-2001):
  - Uno: redondear «por exceso o por defecto al céntimo más próximo» y, si sale «exactamente la mitad de un céntimo», «a la cifra superior».
  - Dos: «En ningún caso podrá modificarse el importe a pagar, liquidar o contabilizar como saldo final, como consecuencia de redondeos practicados en operaciones intermedias».
  - Cuatro: los precios unitarios convertidos se toman con seis decimales.
  - Ojo: el artículo regula la conversión de pesetas a euros. Aquí se aplica por analogía, como hace el propio TEAC («resulta ilustrativo»). El TEAC llama a ese método «redondeo aritmético» y dice que la Inspección lo admite.
- **Lo que pide la factura** (RD 1619/2012, [BOE-A-2012-14696](https://www.boe.es/buscar/act.php?id=BOE-A-2012-14696#a6)):
  - art. 6.1.f: el importe de cada operación, «incluyendo el precio unitario sin Impuesto», y los descuentos que no estén en ese precio;
  - art. 6.1.g y h: el tipo o tipos, y la cuota «que deberá consignarse por separado»;
  - art. 6.2.c: la base, por separado para cada tipo;
  - art. 7.1.f y g, para las simplificadas: el tipo, la base de cada tipo si hay varios, y la contraprestación total.
  - No dice si la cuota se calcula línea a línea o sobre la base de cada tipo.
- **Dónde se redondea, según la doctrina:**
  - El TEAC, con precios con IVA incluido: redondear unidad a unidad causó una distorsión de casi 600.000 €, y «lo más coherente es realizar el redondeo al final». Cuanto más tarde se redondea, menos se distorsiona.
  - El TJUE (C-302/07, ap. 60, citado por el TEAC): con precios sin IVA, la cuota que paga el cliente y la que se ingresa «es idéntica, independientemente del método de redondeo aplicado».
  - El TJUE (C-302/07, ap. 38, citado por el TEAC): el Derecho de la Unión «no se opone a la aplicación de una norma nacional que exija el redondeo al alza de las cuotas del IVA cuando la fracción de la unidad monetaria más pequeña de que se trate sea igual o superior a 0,5».
  - La DGT: su buscador devuelve cuatro consultas sobre redondeo, V2162-09, V1919-18, V0602-26 y 1680-02 (precios unitarios con más de dos decimales y el art. 11 de la Ley 46/1998). He verificado su número, los hechos y la pregunta en el buscador oficial, pero **no he podido leer sus contestaciones** (sin verificar).
- **VERI\*FACTU** (validaciones v1.2.2, §15.7, 16 y 17; `errores.properties`):
  - Por cada `DetalleDesglose`, uno por tipo de IVA: `CuotaRepercutida = Base × Tipo / 100 ± 10,00 €`, y la cuota con el mismo signo que la base. Si no se cumple, el registro se rechaza (1142 o 1143). No se comprueba cuando `TipoRectificativa = I`.
  - `CuotaTotal` e `ImporteTotal` son las sumas del desglose, con ±10 €. Si no cuadran, aviso 2006 o 2005: el registro queda aceptado con errores y hay que subsanarlo. Los rechazos 1216 y 1210 tienen el mismo texto que esos avisos; cuándo se aplica cada uno es una duda abierta del M0.
  - Los importes son `ImporteSgn12.2Type`, `(\+|-)?\d{1,12}(\.\d{0,2})?`: punto decimal, hasta 12 enteros, hasta 2 decimales y signo opcional. Los tipos son `Tipo2.2Type`, `\d{1,3}(\.\d{0,2})?`, sin signo.
- **La huella depende del texto.** `12.1` y `12.10` dan huellas distintas ([`m0/03-huellas.md`](../m0/03-huellas.md) §6, filas 14 a 20), aunque la AEAT dice que los dos son «igualmente válidos». Sin certificado no se puede saber cuál usa ella (ADR-002). La huella se decide en el ADR-013 (M2), pero el texto de los importes hace falta ya en la API del M1.
- **La retención de IRPF no entra en el registro ni en el importe total** (FAQ de desarrolladores v1.4, nº 19). Se calcula «sobre los ingresos íntegros satisfechos» (Reglamento del IRPF, art. 95.1, [BOE-A-2007-6820](https://www.boe.es/buscar/act.php?id=BOE-A-2007-6820)).
- **Un caso real:** 134,50 × 21 % = 28,245 exacto. Con `double` sale 28,2449… y se redondea a 28,24 ([josemmo/Verifactu-PHP#88](https://github.com/josemmo/Verifactu-PHP/issues/88)). Con `HALF_UP` da 28,25 y con `HALF_EVEN`, 28,24.

¿Con qué tipo de dato, qué escala, qué modo y en qué momento se redondean los importes, y con qué texto se escriben?

## Factores de la decisión

- **Exactitud:** el test de propiedades del M1 compara con igualdad, no con un margen.
- **Seguir la regla general española** donde el IVA no tiene una propia.
- **No apoyarse en el margen de ±10 € de la AEAT.**
- **Rectificativas por diferencias con signo negativo** que se comporten igual que las facturas normales.
- **Un solo texto por importe** en la API, el XML, el QR y la huella.
- **Pocos puntos de redondeo, todos con nombre**, para que sean fáciles de explicar.

## Opciones consideradas

- **Modo de redondeo:** `HALF_UP` o `HALF_EVEN`.
- **Momento de la cuota:** por línea, sumando después las cuotas redondeadas, o una vez por tipo, sobre la suma de las bases.
- **Texto de los importes:** siempre dos decimales, la forma mínima (`12.1`, `100`) o dejarlo para el ADR-013.

`double` no se evaluó: no es exacto, y el caso de josemmo#88 lo muestra.

## Decisión

Opción elegida: **`BigDecimal` con `RoundingMode.HALF_UP` al céntimo; un redondeo por línea y otro por tipo de IVA; y el texto de los importes siempre con dos decimales y punto**, porque sigue la regla general española (Ley 46/1998), hace que cada cuota coincida con la fórmula de la AEAT sin usar su margen y deja un único texto para la huella.

- **Tipos y escalas:**

  | Dato | Java | PostgreSQL | Por qué |
  |---|---|---|---|
  | Importe: línea, base, cuota, total y retención | `BigDecimal`, escala 2 | `numeric(14,2)` | 12 enteros y 2 decimales, como `ImporteSgn12.2Type` |
  | Precio unitario sin IVA | `BigDecimal`, hasta 6 decimales | `numeric(18,6)` | Seis decimales, como el art. 11.Cuatro de la Ley 46/1998 para los precios unitarios |
  | Cantidad | `BigDecimal`, hasta 3 decimales | `numeric(15,3)` | Kilos, horas |
  | Porcentaje: IVA, IRPF y descuento | `BigDecimal`, escala 2 | `numeric(5,2)` | Como `Tipo2.2Type` |

  - Nunca `double` ni `float`. Nunca `new BigDecimal(double)`: su documentación dice que da resultados «somewhat unpredictable».
  - Un tipo propio `Importe` con escala 2. Se construye con `setScale(2, RoundingMode.UNNECESSARY)`, que lanza una excepción si sobran decimales. Así ningún importe sin redondear entra por descuido.
  - `Importe` se compara con `compareTo`, no con `equals`: para `BigDecimal`, `2.0` y `2.00` no son `equals`.
  - Las columnas llevan escala declarada. PostgreSQL redondearía un valor con más decimales, y además igual que `HALF_UP` («rounds ties away from zero»), pero huella nunca debe dejar que lo haga: el redondeo es explícito en Java.
- **Modo: `HALF_UP`.** La mitad se aleja del cero: 28,245 da 28,25 y −28,245 da −28,25. Es la regla de la Ley 46/1998 y el «redondeo aritmético» del TEAC, y el TJUE lo admite (C-302/07, ap. 38). Es simétrico: redondear −x da −(redondear x).
- **Dónde se redondea: en cuatro sitios y en ninguno más.**
  1. **Importe de cada línea:** `cantidad × precio × (100 − descuento) / 100`, calculado exacto y redondeado una vez. En la v1 el descuento de línea es un porcentaje. El descuento en euros que se imprime es la diferencia entre `cantidad × precio` redondeado y el importe de la línea, para que la línea cuadre.
  2. **Base de cada tipo:** la suma de los importes de sus líneas. Es exacta: no se redondea.
  3. **Cuota de cada tipo:** `base × tipo / 100`, redondeada una vez. No se calcula IVA por línea.
  4. **Retención de IRPF:** `suma de las bases × porcentaje / 100`, redondeada una vez por factura.

  Los totales son sumas exactas: `CuotaTotal = Σ cuotas`; `ImporteTotal = Σ bases + CuotaTotal`; `Total a pagar = ImporteTotal − retención`. Los productos y la división entre 100 son exactos con `BigDecimal`, así que no hay redondeos intermedios (art. 11.Dos).

  ```java
  // Cuota de un tipo: un solo redondeo, sobre la base ya sumada de sus líneas.
  BigDecimal base = new BigDecimal("134.50");
  BigDecimal tipo = new BigDecimal("21.00");
  BigDecimal cuota = base.multiply(tipo)                 // 2824.5000, exacto
                         .movePointLeft(2)               // 28.245000, exacto
                         .setScale(2, RoundingMode.HALF_UP); // 28.25; HALF_EVEN daría 28.24
  String texto = cuota.toPlainString();                  // "28.25", sin locale ni exponente
  ```

  **Por qué por tipo y no por línea:** el desglose del registro va por tipo, y la AEAT compara la cuota de cada tipo con `base × tipo / 100`. Así la diferencia es siempre menor de medio céntimo, sin usar el margen de 10 €. Y es redondear lo más tarde posible dentro de la factura, que es lo que el TEAC considera menos distorsionador.
- **Rectificativas por diferencias (R1, R4 y R5):**
  - Sus líneas llevan la diferencia con signo: cantidad negativa para una devolución o un abono. Se calculan con las mismas cuatro reglas.
  - Como `HALF_UP` es simétrico, el abono total de una factura da exactamente sus bases, cuotas y retención cambiadas de signo.
  - La AEAT no comprueba la cuota ni el signo si `TipoRectificativa = I` (§15.7). huella cumple igualmente las dos reglas, porque la cuota sale de la misma fórmula.
  - En F1 y F2 ninguna base de un tipo puede ser negativa: lo que se devuelve va en una rectificativa.
- **Fuera de la v1:**
  - Precios con IVA incluido. Los del catálogo son sin IVA, porque la factura completa tiene que mostrar el precio unitario sin impuesto (art. 6.1.f). Si se añaden para las simplificadas, la base se saca una vez por tipo (`total / (1 + tipo / 100)`) y la cuota por diferencia, nunca unidad a unidad (TEAC).
  - Descuentos sobre toda la factura: obligan a repartirlos entre tipos.
- **Texto canónico de los importes:**
  - Siempre dos decimales, punto decimal, `-` solo si es negativo, sin `+`, sin separador de miles y sin exponente: `12.10`, `100.00`, `-5.00`, `0.00`. Patrón: `-?\d{1,12}\.\d{2}`, que cabe en `ImporteSgn12.2Type`.
  - Se obtiene con `toPlainString()` de un `Importe` de escala 2. Nunca con `toString()`: con escala negativa usa exponente (`6E+2`, según su documentación). Nunca con `String.format` ni `NumberFormat` con el locale por defecto: en `es_ES` sale coma.
  - Los porcentajes se escriben igual: `21.00`.
  - Se usa en la API, en el XML, en la URL del QR y, en el M2, en la huella. En el JSON va como texto, no como número, para que nadie lo pase por coma flotante.
  - El PDF usa otro formateador, solo de presentación: `1.234,50 €`.
  - El ADR-013 decide cómo se calcula y se guarda la huella, pero usa este texto para `CuotaTotal` e `ImporteTotal`. Si encontrara un motivo para cambiarlo, escribe un ADR que sustituya este punto.
- **El front-end no calcula importes que valgan.** Puede enseñar una vista previa, pero los importes salen del back-end. JavaScript redondea las mitades hacia +∞: `Math.round(-20.5)` da `-20` (MDN).

### Consecuencias

- Bien, porque la cuota de cada tipo coincide con la fórmula de la AEAT con menos de medio céntimo de diferencia. Los errores 1142, 2005 y 2006 no pueden salir por un redondeo.
- Bien, porque los totales son sumas exactas, y el test de propiedades compara con igualdad.
- Bien, porque un abono total deja a cero cada tipo, la retención incluida.
- Bien, porque hay un solo texto por importe, y la escala 2 de la base de datos lo da sin más transformación.
- Mal, porque la Ley 46/1998 se aplica por analogía: ninguna norma del IVA fija el redondeo. Si alguna de las cuatro consultas de la DGT sin leer dijera otra cosa, hay que revisar este ADR.
- Mal, porque la factura no muestra el IVA de cada línea, solo el de cada tipo. Es lo que pide el reglamento (la base por tipo y la cuota por separado), pero hay clientes que lo esperan por línea.
- Mal, porque una factura más su rectificativa parcial puede diferir en un céntimo de calcular la cuota sobre la base final. Cada factura se calcula sola, y el libro suma lo que dicen las facturas.
- Mal, porque para los datos de `ejemploRegistro.xml` huella escribe `41.40` donde el ejemplo dice `41.4`. La comparación con ese ejemplo (ADR-002) tiene que ser numérica en los importes. El vector de la huella no cambia: se prueba con el texto literal del ejemplo.
- Mal, porque no se sabe si la AEAT calcula la huella sobre el texto literal o lo normaliza (ADR-002). Queda como supuesto del simulador.
- Pendiente: leer las contestaciones de V2162-09, V1919-18, V0602-26 y 1680-02.
- Pendiente: precios con IVA incluido y descuentos globales, si se amplía la v1.
- Pendiente: el ADR-013 usa el texto de este ADR para la huella.

### Confirmación

- **Test de propiedades (jqwik)** con facturas al azar: líneas con cantidades de hasta 3 decimales, precios de hasta 6, descuentos, tipos del 21, 10 y 4 % mezclados, y rectificativas con signo negativo. Para cualquiera de ellas:
  - la base de cada tipo es igual a la suma de sus líneas;
  - la cuota de cada tipo es `base × tipo / 100` redondeado con `HALF_UP`, y se aleja menos de 0,005 € del valor exacto;
  - `CuotaTotal`, `ImporteTotal` y el total a pagar son sumas exactas;
  - cambiar el orden de las líneas no cambia ningún total;
  - la factura más su abono total da cero en cada tipo y en la retención;
  - cada importe serializado cumple `^-?\d{1,12}\.\d{2}$` y, al leerlo, vuelve a dar el mismo valor.
- **Ejemplos fijos:**
  - 134,50 al 21 % da `28.25`;
  - 0,125 da `0.13` y −0,125 da `-0.13`;
  - 100 da `100.00`, nunca `1E+2`;
  - una retención del 15 % sobre 1.000,05 da `150.01`.
- **Locale:** el formateador da el mismo texto con el locale por defecto en `es-ES` y en `en-US`.
- **M2:** el XML de todos los tests valida contra los XSD.
- **M3:** el simulador aplica 1142, 2005 y 2006 con ±10 €, y no salta nunca con las facturas de huella.

## Pros y contras de las opciones

### `HALF_UP`

- Bien, porque es la regla de la Ley 46/1998, el método aritmético que acepta el TEAC, lo admite el TJUE y es el que espera un cliente o una gestoría.
- Bien, porque coincide con `numeric` de PostgreSQL, que también aleja las mitades del cero.
- Mal, porque con muchas mitades exactas sesga un poco hacia arriba. Con un redondeo por tipo y factura, el efecto es como mucho medio céntimo por tipo.

### `HALF_EVEN`

- Bien, porque «statistically minimizes cumulative error» (documentación de Java).
- Mal, porque no es la regla española: 28,245 daría 28,24.
- Mal, porque no coincide con el redondeo de `numeric` en PostgreSQL.

### Cuota por línea

- Bien, porque el IVA de cada línea se ve en la factura.
- Mal, porque la suma de las cuotas redondeadas se aparta de `base × tipo / 100` hasta medio céntimo por línea. Con muchas líneas, se fía del margen de la AEAT.
- Mal, porque multiplica los redondeos, que es lo que el TEAC consideró distorsionador.

### Cuota por tipo

- Bien, porque es exactamente lo que comprueba la AEAT y lo que pide el art. 6.2.
- Mal, porque no da IVA por línea.

### Siempre dos decimales

- Bien, porque es lo que ya da una columna `numeric(14,2)`.
- Bien, porque la plantilla del QR de la AEAT es `importe=NNNNNNNNN.DD` y su cotejo de pruebas responde `"importe":"241.40"`.
- Bien, porque la AEAT dice que con uno o con dos decimales son «igualmente válidos» para la huella. Y Verifactu-PHP, una biblioteca abierta para VERI\*FACTU, solo admite `\d{1,12}\.\d{2}`; en sus issues no he encontrado ningún problema de huella.
- Mal, porque el registro de ejemplo de la AEAT y el ejemplo del QR usan la forma mínima (`41.4`, `241.4`).

### La forma mínima

- Bien, porque coincide con esos ejemplos de la AEAT.
- Mal, porque exige `stripTrailingZeros()`, que con `toString()` da exponente, y porque `100` se queda sin punto decimal. Es una transformación más que puede salir mal.

### Dejarlo para el ADR-013

- Mal, porque la API del M1 ya necesita un texto, y cambiarlo después rompería los clientes y los datos de prueba.

## Más información

- Normativa:
  - [Ley 46/1998, art. 11 (BOE-A-1998-29216)](https://www.boe.es/buscar/act.php?id=BOE-A-1998-29216#a11);
  - [RD 1619/2012, arts. 6, 7 y 15 (BOE-A-2012-14696)](https://www.boe.es/buscar/act.php?id=BOE-A-2012-14696);
  - [Reglamento del IRPF, art. 95.1 (BOE-A-2007-6820)](https://www.boe.es/buscar/act.php?id=BOE-A-2007-6820).
- Doctrina: TEAC R.G. 2233/2022, con las sentencias del TJUE C-484/06 y C-302/07, y las consultas de la DGT sin leer. URL, citas y qué está verificado: [`m1/005-006-numeracion-y-redondeo.md`](../m1/005-006-numeracion-y-redondeo.md).
- AEAT: validaciones v1.2.2 (§15.7, 16 y 17), `SuministroInformacion.xsd` y `errores.properties` (copias en [`m0/aeat/`](../../m0/aeat/)), especificaciones del QR v0.5.0 (§5 y §6) y FAQ de desarrolladores v1.4, nº 19.
- Java y PostgreSQL: [`RoundingMode`](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/math/RoundingMode.html), [`BigDecimal`](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/math/BigDecimal.html) y [tipos numéricos](https://www.postgresql.org/docs/current/datatype-numeric.html).
- Proyecto: [`propuesta.md`](../propuesta.md) (reto 5), [`m0/03-huellas.md`](../m0/03-huellas.md) (§6 a §8), [`m0/04-05-multiempresa-y-fiscal.md`](../m0/04-05-multiempresa-y-fiscal.md) (§B.3, §B.6 y §B.8) y [`m0/06-soluciones-existentes.md`](../m0/06-soluciones-existentes.md) (§2.7).
- Relacionados:
  - ADR-002 (simulador: el formato es un supuesto suyo);
  - ADR-003 (acceso a datos);
  - ADR-005 (numeración: los cálculos van antes de tomar el contador);
  - ADR-013 (huella).
