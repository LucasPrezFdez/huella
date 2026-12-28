# M0 · Punto 3: ¿me salen las huellas de los ejemplos oficiales?

> Anexo del M0, escrito el 14-12-2026. Lo que aquí es «la carpeta de trabajo» o `<trabajo>\…` eran las descargas de ese día, que no se conservan. Lo que hace falta para seguir está en [`m0/`](../../m0/). El resumen y las decisiones están en [`m0-validacion.md`](../m0-validacion.md).

Fecha: 14-12-2026. Resultado: **sí, las tres coinciden** carácter a carácter con Node (v24.21.0) y, como comprobación independiente, con `sha256sum`. El script de Java (jshell) está escrito y revisado a mano, pero **está pendiente de ejecutar** porque en el equipo no hay JDK.

## 1. Documento y versión

| Dato | Valor |
|---|---|
| Título | «Detalle de las especificaciones técnicas para generación de la huella o hash de los registros de facturación» |
| Autor y versión | AEAT, Departamento de Informática Tributaria. **Versión 0.1.2, de 27/08/2024** (portada, pág. 1) |
| URL | https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Veri-Factu_especificaciones_huella_hash_registros.pdf |
| Descargado | 14-12-2026 con `curl.exe`. HTTP 200, `Content-Type: application/pdf`, `Last-Modified: Tue, 08 Oct 2024 09:58:51 GMT` |
| Archivo | `<trabajo>\descargas\huella\huella.pdf`: 1 174 110 bytes, PDF 1.5, 13 páginas. SHA-256 `f4334c254bb875b417247b54315199f89d75a8c4814dfd1e86efec562653d7de` |
| Historial (pág. 1) | 0.1.0, 27/05/2024: versión inicial. 0.1.1, 10/06/2024: «Corrección campos ejemplos hash anulación». 0.1.2, 27/08/2024: «Aclaración tratamiento de valores numéricos en el hash (ImporteTotal y/o CuotaTotal). Recodificación ejemplo generación huella.» |

**¿Hay una versión más reciente?** No. La página índice de la AEAT (descargada el 14-12-2026, `Last-Modified: Mon, 14 Dec 2026 11:57:19 GMT`) sigue enlazando la misma URL con el texto «Detalle de las especificaciones técnicas para la generación de la huella o hash de los registros (v0.1.2) (1,11 MB)». Solo hay una versión, así que no hay dos que anotar.

Aviso para otros puntos del M0: en esa misma página, las preguntas frecuentes salen como «Preguntas frecuentes de empresas de desarrollo (actualizado 14-12-2026)». En `fuentes.md` figuran como v1.3, de 04-12-2025. No lo he comprobado porque queda fuera de este punto.

Cómo se leyó: el texto del PDF se extrajo con la herramienta Read, que sacó el texto y una imagen de cada página. El ejemplo en Java de la pág. 8 es una **imagen** incrustada (objeto 102, 1166 × 1040 px). La extraje a PNG con un script propio de Node (`listar-imagenes.mjs`) y la transcribí desde la imagen a resolución completa.

## 2. Reglas del documento, citadas

- **Algoritmo** (pág. 4): «En la fecha de publicación de este documento el único algoritmo permitido es **SHA-256**.» Remite a la lista L12 del apartado 6 del anexo de la orden.
- **Campos y orden** (pág. 5): «La información sobre la que se realizará la huella o «hash» será la de los siguientes campos contenidos en el fichero XML de los registros de facturación o de evento, en el orden enunciado, que coincide con su aparición en los correspondientes diseños de registros publicados en el anexo de la orden.»
  - Alta, §3 a): `IDEmisorFactura`, `NumSerieFactura`, `FechaExpedicionFactura`, `TipoFactura`, `CuotaTotal`, `ImporteTotal`, `Huella` (en `RegistroAlta/Encadenamiento/RegistroAnterior/Huella`) y `FechaHoraHusoGenRegistro`.
  - Anulación, §3 b): `IDEmisorFacturaAnulada`, `NumSerieFacturaAnulada`, `FechaExpedicionFacturaAnulada`, `Huella` (en `RegistroAnulacion/Encadenamiento/RegistroAnterior/Huella`) y `FechaHoraHusoGenRegistro`.
  - Evento, §3 c), págs. 5-6: `NIF`, `ID`, `IdSistemaInformatico`, `Version`, `NumeroInstalacion`, `NIF` (del obligado), `TipoEvento`, `HuellaEvento` y `FechaHoraHusoGenEvento`. **El documento no trae ningún ejemplo de evento.**
- **Formato de la cadena** (pág. 6): «los datos se concatenarán –en el orden descrito para cada caso– en una única cadena de texto con formato String, siguiendo la estructura descrita a continuación: `nombreCampo1=valorCampo1&nombreCampo2=valorCampo2&nombreCampoN=valorCampoN`».
- **Nombres** (pág. 6): «El nombre del campo será un valor constante tal y como se describe en el XML del diseño de registro.»
- **Valores, espacios y ceros** (pág. 6): «Los valores de los campos deberán tener la misma información contenida en el campo correspondiente del fichero XML, pero eliminando los espacios al inicio y al final de cada valor y en los campos numéricos se tratarán indistintamente los valores con una o dos posiciones en los decimales, sin tener relevancia los ceros a la derecha, considerándose todos igualmente válidos para la generación de la huella o hash.»
  - Ejemplo de espacios (pág. 6): «si el campo NumSerieFactura contiene la siguiente información: `<NumSerieFactura> 12345678 / G33 </NumSerieFactura>` se obtendrá el valor “12345678 / G33”». Los espacios interiores se mantienen.
  - Ejemplo de ceros (pág. 6): «si el campo ImporteTotal contiene la siguiente información: `<ImporteTotal>123.1</ImporteTotal>` se tratará correctamente, de la misma forma que si se informara `<ImporteTotal>123.10</ImporteTotal>`.»
- **Campos vacíos** (págs. 6-7): «Si el campo no aparece en el registro (o aparece, pero sin valor), en la cadena de caracteres solo se deberá poner el nombre del campo y el carácter “=” (sin valor a continuación)». Ejemplo: «Primer registro de facturación, donde no hay una huella “anterior”: `…ImporteTotal=123.45&Huella=&FechaHoraHusoGenRegistro=…`». En los eventos, `NIF=89890001K&ID=&IdSistemaInformatico=…`.
- **Codificación** (pág. 7): «Dicha cadena de caracteres será codificada en un array de bytes en formato **UTF-8** para generar la entrada del algoritmo».
- **Salida** (pág. 9): «En sistema **hexadecimal**. En **mayúsculas**. El tamaño será de **64 caracteres alfanuméricos**.» Va en `RegistroAlta/Huella`, `RegistroAnulacion/Huella` o `RegistroEvento/Evento/HuellaEvento`.
- **Primer registro** (pág. 9): se indica `PrimerRegistro` = «S» y «no será necesario informar los campos de los bloques “RegistroAnterior”», pero «también será necesario generar el contenido de los campos Huella». `PrimerRegistro` no forma parte de la cadena.
- **Validación** (pág. 13): «Cuando en una remisión de un sistema «VERI*FACTU» la huella informada no coincida con el cálculo realizado por la AEAT, el registro de facturación se marcará como “**Aceptado con errores**”.» O sea, una huella mal calculada **no se rechaza**: hay que leer el estado de cada registro en la respuesta.
- **Fechas**: el documento **no dice nada** de su formato. Solo aparece en los ejemplos (`01-01-2024` y `2024-01-01T19:20:30+01:00`, págs. 10-12) y en la regla general de usar «la misma información contenida en el campo correspondiente del fichero XML» (pág. 6). El formato lo fija el diseño de registro, que está pendiente de leer (M0, punto 2).

## 3. Los tres ejemplos, literales

En el PDF, las cadenas y las huellas salen partidas en varias líneas. Copio primero el texto tal como lo da la extracción, con sus saltos, y después la versión unida, sin saltos ni espacios, que es la que se calcula.

### Caso 1 (§6.1, pág. 10): primer registro, de alta

Datos de entrada «en el XML»:

1. IDEmisorFactura: `89890001K`
2. NumSerieFactura: `12345678/G33`
3. FechaExpedicionFactura: `01-01-2024`
4. TipoFactura: `F1`
5. CuotaTotal: `12.35`
6. ImporteTotal: `123.45`
7. Huella (*): *(vacío)*. «(*) Sin contenido, al tratarse del primer registro de ese SIF y, por tanto, no haber registro de facturación anterior.»
8. FechaHoraHusoGenRegistro: `2024-01-01T19:20:30+01:00`

Cadena, tal como sale en el PDF:

```
IDEmisorFactura=89890001K&NumSerieFactura=12345678/G33&FechaExped
icionFactura=01-01-
2024&TipoFactura=F1&CuotaTotal=12.35&ImporteTotal=123.45&Huella=&Fec
haHoraHusoGenRegistro=2024-01-01T19:20:30+01:00
```

Llamada que trae el documento: `calcularHuella("IDEmisorFactura=…+01:00”);`. Abre con comilla recta `"` y cierra con la tipográfica `”`.

Cadena unida (199 caracteres):

```
IDEmisorFactura=89890001K&NumSerieFactura=12345678/G33&FechaExpedicionFactura=01-01-2024&TipoFactura=F1&CuotaTotal=12.35&ImporteTotal=123.45&Huella=&FechaHoraHusoGenRegistro=2024-01-01T19:20:30+01:00
```

Huella esperada (en el PDF, `3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F3` / `8F12F60`):

```
3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60
```

### Caso 2 (§6.2, pág. 11): alta encadenada

Datos: IDEmisorFactura `89890001K`; NumSerieFactura `12345679/G34`; FechaExpedicionFactura `01-01-2024`; TipoFactura `F1`; CuotaTotal `12.35`; ImporteTotal `123.45`; Huella `3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60`, la del caso 1; FechaHoraHusoGenRegistro `2024-01-01T19:20:35+01:00`.

Cadena, tal como sale en el PDF:

```
IDEmisorFactura=89890001K&NumSerieFactura=12345679/G34&FechaExped
icionFactura=01-01-
2024&TipoFactura=F1&CuotaTotal=12.35&ImporteTotal=123.45&Huella=3C46
4DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12
F60&FechaHoraHusoGenRegistro=2024-01-01T19:20:35+01:00
```

Cadena unida (263 caracteres):

```
IDEmisorFactura=89890001K&NumSerieFactura=12345679/G34&FechaExpedicionFactura=01-01-2024&TipoFactura=F1&CuotaTotal=12.35&ImporteTotal=123.45&Huella=3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60&FechaHoraHusoGenRegistro=2024-01-01T19:20:35+01:00
```

Huella esperada (en el PDF, `F7B94CFD8924EDFF273501B01EE5153E4CE8F259766F88CF6ACB8935802` / `A2B97`):

```
F7B94CFD8924EDFF273501B01EE5153E4CE8F259766F88CF6ACB8935802A2B97
```

### Caso 3 (§6.3, pág. 12): anulación encadenada

Datos: IDEmisorFacturaAnulada `89890001K`; NumSerieFacturaAnulada `12345679/G34`; FechaExpedicionFacturaAnulada `01-01-2024`; Huella `F7B94CFD8924EDFF273501B01EE5153E4CE8F259766F88CF6ACB8935802A2B97`, la del caso 2; FechaHoraHusoGenRegistro `2024-01-01T19:20:40+01:00`.

Cadena, tal como sale en el PDF:

```
IDEmisorFacturaAnulada=89890001K&NumSerieFacturaAnulada=12345679/G
34&FechaExpedicionFacturaAnulada=01-01-
2024&Huella=F7B94CFD8924EDFF273501B01EE5153E4CE8F259766F88CF
6ACB8935802A2B97&FechaHoraHusoGenRegistro=2024-01-
01T19:20:40+01:00
```

La llamada de este caso usa comillas tipográficas a los dos lados: `calcularHuella(“…”);`.

Cadena unida (232 caracteres):

```
IDEmisorFacturaAnulada=89890001K&NumSerieFacturaAnulada=12345679/G34&FechaExpedicionFacturaAnulada=01-01-2024&Huella=F7B94CFD8924EDFF273501B01EE5153E4CE8F259766F88CF6ACB8935802A2B97&FechaHoraHusoGenRegistro=2024-01-01T19:20:40+01:00
```

Huella esperada (en el PDF, `177547C0D57AC74748561D054A9CEC14B4C4EA23D1BEFD6F2E69E3A388` / `F90C68`):

```
177547C0D57AC74748561D054A9CEC14B4C4EA23D1BEFD6F2E69E3A388F90C68
```

La cadena encadena altas y anulaciones: la anulación toma la huella de la última alta (caso 2). Esto sirve para el punto 4 del M0.

## 4. El ejemplo en Java (§4, pág. 8), transcrito de la imagen

```java
public class GeneradorHuella {

    public static String getHashVerifactu(String msg) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            return new Base16(false)
                    .encodeAsString(digest.digest(msg.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalArgumentException("Error al generar la huella SHA", e);
        }
    }

    public static String getReferenciaRegistroAlta(String nifEmisor, String numFacturaSerie, String fechaExpedicion,
            String tipoFactura, String cuotaTotal, String importeTotal, String huellaAnterior,
            String fechaHoraUsoRegistro) {
        StringBuilder sb = new StringBuilder();
        return sb.append(getValorCampo("IDEmisorFactura", nifEmisor, true))
                .append(getValorCampo("NumSerieFactura", numFacturaSerie, true))
                .append(getValorCampo("FechaExpedicionFactura", fechaExpedicion, true))
                .append(getValorCampo("TipoFactura", tipoFactura, true))
                .append(getValorCampo("CuotaTotal", cuotaTotal, true))
                .append(getValorCampo("ImporteTotal", importeTotal, true))
                .append(getValorCampo("Huella", huellaAnterior, true))
                .append(getValorCampo("FechaHoraHusoGenRegistro", fechaHoraUsoRegistro, false)).toString();
    }

    public static String getValorCampo(String nombre, String valor, boolean separador) {
        String campo = nombre + "=" + ((valor == null) ? "" : valor.trim());
        if (separador)
            return campo + "&";
        else
            return campo;
    }

    public static String getValorCampoEncoded(String nombre, String valor, boolean separador)
            throws UnsupportedEncodingException {
        String campo = nombre + "=" + URLEncoder.encode(valor, "UTF-8");
        if (separador)
            return campo + "&";
        else
            return campo;
    }

    public static String calcularHuellaAlta(String nifEmisor, String numFacturaSerie, Date fechaExpedicion,
            String tipoFactura, String cuotaTotal, String importeTotal, String huellaAnterior,
            String fechaHoraUsoRegistro) {
        String ref = getReferenciaRegistroAlta(nifEmisor, numFacturaSerie, formatea(fechaExpedicion), tipoFactura,
                cuotaTotal, importeTotal, huellaAnterior, fechaHoraUsoRegistro);
        return getHashVerifactu(ref);
    }

}
```

Lo que hay que saber del ejemplo:

- `Base16(false)` no es del JDK. Coincide con `org.apache.commons.codec.binary.Base16` de Apache Commons Codec (1.15 o superior), donde `false` significa que no use minúsculas. El documento no dice de qué librería viene. En `huellas.jsh` se sustituye por `String.format("%02X", …)`.
- `formatea(Date)` **no está definido** en el documento. Por los ejemplos, debe dar `dd-MM-yyyy`.
- `getValorCampoEncoded` está definido, pero **nadie lo usa**. Si se usara, la huella cambiaría: experimento 44.
- La variable se llama `fechaHoraUsoRegistro`, sin «H». El nombre del campo sí está bien: `FechaHoraHusoGenRegistro`. Si alguien copia la variable como nombre del campo, la huella cambia: experimento 46.
- Los ejemplos del §6 llaman a `calcularHuella(String)`, que no existe en la clase. Su equivalente es `getHashVerifactu(String)`.
- Solo hay ejemplo de alta. Para la anulación hay que escribir el método análogo (`getReferenciaRegistroAnulacion` en `huellas.jsh`).
- Recorta con `String.trim()`, que quita los caracteres de U+0000 a U+0020. Esto importa en los experimentos 6 a 9.
- En la pág. 3 se cita la «Orden XXXXXXX». Es un hueco sin rellenar; se trata de la Orden HAC/1177/2024.

## 5. Resultados

`node huellas.mjs`, con Node v24.21.0, el 14-12-2026:

| Caso | Cadena calculada frente a la del PDF | Huella calculada | ¿Igual a la oficial? |
|---|---|---|---|
| 1 · alta, primer registro | Idéntica (199 caracteres) | `3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60` | **Sí**, carácter a carácter |
| 2 · alta encadenada | Idéntica (263) | `F7B94CFD8924EDFF273501B01EE5153E4CE8F259766F88CF6ACB8935802A2B97` | **Sí** |
| 3 · anulación encadenada | Idéntica (232) | `177547C0D57AC74748561D054A9CEC14B4C4EA23D1BEFD6F2E69E3A388F90C68` | **Sí** |

- Formato: hexadecimal en **mayúsculas**, 64 caracteres, sin separadores. `createHash('sha256').digest('hex')` da minúsculas, así que hay que pasar a mayúsculas con `.toUpperCase()`.
- Encadenamiento: el script no copia la huella anterior del PDF. Usa la que acaba de calcular (la del caso 1 para el caso 2, y la del caso 2 para el caso 3). Así se comprueba la cadena entera.
- Comprobación independiente: `printf '%s' '<cadena>' | sha256sum` da las mismas tres huellas, en minúsculas.
- `huellas.jsh`: sus seis literales (tres cadenas y tres huellas) son idénticos byte a byte a los de `huellas.mjs`, y cada cadena da su huella con `sha256sum`. Las llaves y los paréntesis cuadran. Lo **revisé a mano**, pero **no lo he ejecutado**. En la revisión encontré y corregí un error: había escrito una barra invertida seguida de «u» en un comentario, y Java no lo compila porque trata los escapes Unicode incluso en los comentarios.

## 6. Experimentos: qué cambia la huella y qué no

Script: `experimentos-huella.mjs`. Parte del caso 1 (y del caso 2 en la fila 53) y cambia una sola cosa cada vez. «Referencia» es la huella oficial, salvo en las filas marcadas como *hipotético*, donde es la de la variante base indicada; esos registros no salen del documento y son inventados para comparar dos formas del mismo dato. «Recortado como en Java» significa quitar los caracteres de U+0000 a U+0020, como `String.trim()`.

| # | Regla | Variante | ¿Igual a la referencia? | Huella obtenida |
|---|---|---|---|---|
| 1 | Referencia | Caso 1 tal cual (oficial) | **Sí** | `3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60` |
| 2 | Espacios | NumSerieFactura "  12345678/G33  " recortado como en Java (trim) | **Sí** | `3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60` |
| 3 | Espacios | NumSerieFactura "  12345678/G33  " sin recortar | No | `9AD1AB5FAB3101A1153CF1B26ACEF3A0BF2D4679C4B639AE393BFFA4C47D8CB5` |
| 4 | Espacios | Tabulador y salto de línea en los extremos, recortado como en Java | **Sí** | `3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60` |
| 5 | Espacios | Espacio interior "12345678 /G33" (trim no lo quita) | No | `7B6D8EA781F9AF34E5EF21F457AC9629C49734A781285E08B2C089231A9DA6B1` |
| 6 | Espacios | Espacio duro U+00A0 al final, recortado como en Java (no lo quita) | No | `00C093784FA5674CC1BDE5A0DE0CE53645E497271D7CB2780F9F66DBF98B693E` |
| 7 | Espacios | Espacio duro U+00A0 al final, recortado como en JS (sí lo quita) | **Sí** | `3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60` |
| 8 | Espacios | BOM U+FEFF al principio, recortado como en Java (no lo quita) | No | `75C488BD22A2A2100162F50B205E21A4C7A89887B5CF1037B2A982AEA90624EC` |
| 9 | Espacios | BOM U+FEFF al principio, recortado como en JS (sí lo quita) | **Sí** | `3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60` |
| 10 | Importes | CuotaTotal "12.350" (un cero más a la derecha) | No | `91FB2B1400911B24D6EDCE520FF5F8FECA09388039166D2FAA982ED26D216DF0` |
| 11 | Importes | ImporteTotal "123.450" | No | `33578219FD6D00E3F9A99C8E93097E9A0212729BA0DA10BC6C2C75216B4194C1` |
| 12 | Importes | CuotaTotal "12,35" (coma decimal, p. ej. String.format con Locale es_ES) | No | `22CACF572790CB934C00273F3A59458887727EEEC90B3FA0557AB4C9349F276C` |
| 13 | Importes | CuotaTotal "+12.35" | No | `3F473AB0870DEAF8BEE6E84D40FE0DC9B2EFF849E83ED399EA8870322AAE64A0` |
| 14 | Importes (hipotético) | CuotaTotal "12.1" frente a "12.1" | **Sí** | `33B02EB1484CA471BE3D44184801EE347E34854FC1F24E7E61AECA84EF6CDD30` |
| 15 | Importes (hipotético) | CuotaTotal "12.10" frente a "12.1" | No | `C4527A4BDF63DDF3474B78B4526B1B2AEA8ADB3F37B940EB0D38AC8DF090D1AD` |
| 16 | Importes (hipotético) | CuotaTotal "12.100" frente a "12.1" | No | `648891ECE88AC2A8153D328F2C62CD446CA43AA66F01D68D4821D22ECCB5A59F` |
| 17 | Importes (hipotético) | ImporteTotal "100" frente a "100" | **Sí** | `A052EF67851290ECBEA982374B169C6807B45D2C41A2B34E97F3996BC84C34F0` |
| 18 | Importes (hipotético) | ImporteTotal "100.0" frente a "100" | No | `B93E9B2C704B999C7254AC4EEA0E1546D6BDC390844E14453B79E90EC2257F00` |
| 19 | Importes (hipotético) | ImporteTotal "100.00" frente a "100" | No | `6FF55686ECB76BECB284EF8F01A37E2C62A98C8A02A1E96C312CC52E6B68BB05` |
| 20 | Importes (hipotético) | ImporteTotal "1E+2" frente a "100" | No | `282A30CB8FF2CD9EFD31F2710F616ACAABC714912453D3167DE32B0CC4D3AB9B` |
| 21 | Huella vacía | "Huella=" con espacios "   ", recortado | **Sí** | `3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60` |
| 22 | Huella vacía | Valor null tratado como "" (getValorCampo del documento) | **Sí** | `3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60` |
| 23 | Huella vacía | Campo Huella omitido (sin "Huella=") | No | `7FA2735546AB49A477F4E919A713A6ED0F5E9F0B6F7F50435D028852F5A2FF36` |
| 24 | Huella vacía | "Huella=null" (concatenar null sin comprobarlo) | No | `775501774D894352136E00C3194119FC190A167C985C93294C9EEDED5A672B35` |
| 25 | Huella vacía | "Huella=" seguido de 64 ceros | No | `BCA62A6922E729E82E7BEAE7A5ADF8304CD21A4462BAC3695796D4F098DD2CA3` |
| 26 | Fechas | FechaExpedicionFactura "2024-01-01" (ISO) | No | `048C3862AF9CAEB9098CC079B6E5DF43B649F89644F11B29588700909C7C9524` |
| 27 | Fechas | FechaExpedicionFactura "1-1-2024" | No | `EF27DB25AD26FD865E77C22B0774F74E59F8C712E9077F5E2B9E00A509CBD2DE` |
| 28 | Fechas | FechaExpedicionFactura "01/01/2024" | No | `810FE2E10D63EFD502BD671ACD795D7C261D6E953B3CD843FAE5A908DE639B9A` |
| 29 | Fechas | FechaHoraHusoGenRegistro "2024-01-01T18:20:30Z" (mismo instante en UTC) | No | `899E91D5403288A4BD25FF77400471BD629EC7DCE560BA4248B76E184A630BD9` |
| 30 | Fechas | FechaHoraHusoGenRegistro "2024-01-01T18:20:30+00:00" (mismo instante) | No | `84389B4E3B0A2FAB60501643B6F4505D11F498BACE43A9DC6C3F27BF96F1C5D3` |
| 31 | Fechas | FechaHoraHusoGenRegistro "2024-01-01T19:20:30.000+01:00" (con milisegundos) | No | `61A704F4DA74ED90DEAF845E3D3AD7EE97B90920596B423B06807081542CC892` |
| 32 | Fechas | FechaHoraHusoGenRegistro "2024-01-01T19:20:30+0100" (huso sin dos puntos) | No | `1CC12B5072077AC5A01EB5B3E55EA1EE293A3FDCBB4705155ECD5A79FAF902AB` |
| 33 | Fechas | FechaHoraHusoGenRegistro "2024-01-01 19:20:30+01:00" (espacio en vez de T) | No | `70CF0B8D36A43C1412ECE1134AEC4CD5212A315BD99822C81A1D8BBEAC2374BD` |
| 34 | Fechas | FechaHoraHusoGenRegistro "2024-01-01T19:20:30" (sin huso) | No | `B1C79489634D71D84BC9737D2536AC2224787932F4D217BF1857C49C65A0756B` |
| 35 | Fechas | Date#toISOString() de JS: "2024-01-01T18:20:30.000Z" | No | `4FCCC795FD1C94986DCD90C82F5C6B3D77D6F5E0C1306829781EE3B50C0CBB8F` |
| 36 | Fechas (hipotético) | "…T19:20+01:00" (sin segundos, como OffsetDateTime#toString con :00) frente a "…T19:20:00+01:00" | No | `70FACDE6C3B1A0FD7B27B599F551C69EB7A3E912522741223FC6477CBF82726A` |
| 37 | Orden | CuotaTotal e ImporteTotal intercambiados | No | `F21BEB268C8AE521741B1609173075344F4DDF89DA60CF0BAE8EF77C223F3248` |
| 38 | Orden | Campos en orden alfabético | No | `819D2BF3FCCCBEBBA1F4FA63018EE8618A1C92E92744E7D13D62E3F487B947BB` |
| 39 | Orden | Huella al final, después de FechaHoraHusoGenRegistro | No | `076DACEEC0A641D27A1CAFC8082F07FA751BC8D702BF61D87322BE4209612F3D` |
| 40 | Separadores | "&" sobrante al final | No | `76C89B0219E5587D29427F73856AF279E998978C3C2858A08C236F6C9E0F4790` |
| 41 | Separadores | ";" en vez de "&" | No | `79678F4AC120E65B0528F64997D667CB3115BE3E281E98C3C3940C3BE3957A58` |
| 42 | Separadores | Salto de línea en vez de "&" | No | `39A5E93B54B1EA0DCA60C3C139AEB66DF6D25CC02E569471CC7D9B0DAA12DDB9` |
| 43 | Separadores | " = " con espacios alrededor del igual | No | `4632FE3D6387D3E45B07331444325D1916DB7945CE0FE3ABD8BC38DFDD6A50EE` |
| 44 | Separadores | Valores codificados como URL (getValorCampoEncoded del documento) | No | `4B8FB7B9BD47F3A7053A7AA63C44E4EC4DD4A6063A39C86D9C555A0306B3C695` |
| 45 | Nombres | "IdEmisorFactura" en vez de "IDEmisorFactura" | No | `592E6D9B032B6CDA3C5EB81E633F98E4AC478AF573766E6B6ACC7CD8828F5583` |
| 46 | Nombres | "FechaHoraUsoGenRegistro" (sin H, como la variable del ejemplo Java) | No | `0BB96F0EF778DBB10720094EBB2D1633CEDA022094598429B50F34C9EE806D7C` |
| 47 | Valores | TipoFactura "f1" en minúsculas | No | `AC0E6B04A58D222C1CCC6E9CEF1FDEDD024178E42EAA88A47AD391DC83BFA4DA` |
| 48 | Valores | IDEmisorFactura "89890001k" en minúsculas | No | `95384FCF76DFD438A5EBB590AB16875C360673B0798195C7B2A70FF5A34A7271` |
| 49 | Copia del PDF | Salto de línea tras «FechaExped» (copiado del PDF) | No | `7473E2744113724D88C2CFFBB325E2EB5610D476B7D0AC11BD8E3CF9E1995EB9` |
| 50 | Copia del PDF | Salto de línea tras «01-01-» (copiado del PDF) | No | `C002EA482DE0ADC1A300C1CB91043C80972EC62A43DAD980AFB85A6418CCCDB7` |
| 51 | Copia del PDF | Comilla tipográfica ” pegada al final | No | `977965F6BF48CC3BA095B3CFD7A67F9241B828DD90A4DF8D44478A21EBDA1647` |
| 52 | Salida | Hexadecimal en minúsculas (comparado como texto) | No | `3c464daf61acb827c65fda19f352a4e3bdc2c640e9e9fc4cc058073f38f12f60` |
| 53 | Salida | Caso 2 encadenado con la huella anterior en minúsculas | No | `C9A56A2EACC97180BD3467571527F21FED49FF78FE4E1313A3599D16F48C0EB5` |
| 54 | Salida | Base64 en vez de hexadecimal | No | `PEZNr2GsuCfGX9oZ81Kk473CxkDp6fxMwFgHPzjxL2A=` |
| 55 | Codificación | Caso 1 codificado en ISO-8859-1 (todo ASCII) | **Sí** | `3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60` |
| 56 | Codificación | Caso 1 codificado en UTF-16LE | No | `AAF4695140E6A8591A8ED9E9BA01E3A8209F2D5EDC1AA3684B644404660C047C` |
| 57 | Codificación (hipotético) | NumSerieFactura "Nº1/AÑO" en ISO-8859-1 frente a UTF-8 | No | `328D0062723928FF5ED9603F0B010D3C6A5775F1EFC7A6161F20E66E92633400` |
| 58 | Codificación (hipotético) | NumSerieFactura "Nº1/AÑO" en UTF-8 frente a UTF-8 | **Sí** | `69195DE30C823F1B90B405A931FE52D0E6F3372DA19D8F6661799A0165CCDBEB` |

La lista completa de las cadenas usadas en cada fila está en `<trabajo>\scripts\huella\experimentos-salida.md`.

## 7. Tabla de reglas con su evidencia

| Regla | Qué dice el documento | Qué demuestran los cálculos | Consecuencia para «huella» |
|---|---|---|---|
| **Espacios al principio y al final** | Se eliminan «los espacios al inicio y al final de cada valor»; los interiores se mantienen (pág. 6). No define qué es un «espacio» | Con `trim()` de Java, los espacios, tabuladores y saltos de los extremos no cambian la huella (filas 2 y 4). Sin recortar, cambia (3). Un espacio interior la cambia (5). **Java y JS no recortan igual**: `trim()` de Java deja el espacio duro U+00A0 y el BOM U+FEFF, y el de JS los quita (6 a 9) | Recortar con `String.trim()`, como el ejemplo, y no con `strip()`. Mejor aún: rechazar en la entrada los valores con espacios duros, BOM o caracteres de control, porque no se sabe cómo los trata la AEAT |
| **Ceros a la derecha en los importes** | Valores «con una o dos posiciones en los decimales, sin tener relevancia los ceros a la derecha, considerándose todos igualmente válidos»; `123.1` se trata igual que `123.10` (pág. 6) | **SHA-256 no normaliza: `12.1`, `12.10` y `12.100` dan tres huellas distintas** (14 a 16), y lo mismo `100`, `100.0`, `100.00` y `1E+2` (17 a 20). La coma decimal y el signo `+` también la cambian (12 y 13). Así que la regla no puede significar que la huella sea la misma. Solo puede significar que la AEAT acepta las dos formas al validar. El documento no explica cómo lo hace | Calcular la huella sobre **el mismo texto** que va en el XML y usar un único formateador: `BigDecimal` con dos decimales, `toPlainString()` y punto decimal. Nunca `toString()` (puede dar `1E+2` tras `stripTrailingZeros()`), ni `double`, ni `String.format` con el locale por defecto (en `es_ES` da coma). **Probarlo en el entorno de pruebas**: ver el punto 9 |
| **`Huella=` vacío en el primer registro** | Si el campo no aparece o está vacío, se pone solo «nombre=»; ejemplo `…&Huella=&FechaHoraHusoGenRegistro=…` (págs. 6-7). `PrimerRegistro=S` y no se informa `RegistroAnterior` (pág. 9) | `Huella=` vacío, con espacios recortados o con `null` tratado como "" da la huella oficial (1, 21 y 22). Omitir el campo, poner `Huella=null` o 64 ceros la cambia (23 a 25) | Siempre `Huella=` en el primer registro. En Java, `"Huella=" + null` da `"Huella=null"`: el `null` hay que tratarlo como hace `getValorCampo` |
| **Fecha de expedición** | Nada explícito. El ejemplo usa `01-01-2024`; regla general: el mismo texto del XML (págs. 6 y 10) | `2024-01-01`, `1-1-2024` y `01/01/2024` la cambian (26 a 28) | `dd-MM-yyyy`, con ceros a la izquierda, a falta de confirmarlo en el diseño de registro |
| **Fecha, hora y huso de generación** | Nada explícito. El ejemplo usa `2024-01-01T19:20:30+01:00` (págs. 10-12) | El mismo instante en UTC (`Z` o `+00:00`), con milisegundos, con el huso sin dos puntos, con espacio en vez de `T` o sin huso: todo la cambia (29 a 34). `Date#toISOString()` de JS da `…18:20:30.000Z` y no vale (35). Sin segundos también la cambia (36) | Formatear con `yyyy-MM-dd'T'HH:mm:ssxxx`, con «x» minúscula para que el desfase cero salga `+00:00` y no `Z`. Nunca con `OffsetDateTime#toString()`, que omite los segundos cuando son :00. **Guardar el texto exacto** que se puso en el XML: si se regenera desde un `Instant`, puede salir otro huso u otro formato y no cuadrar |
| **Orden de los campos** | «En el orden enunciado», que coincide con el diseño de registro (pág. 5) | Cualquier cambio de orden la cambia (37 a 39) | Orden fijo por tipo de registro, en una constante (como `CAMPOS_ALTA` en `huellas.mjs`) |
| **Separadores** | `nombreCampo1=valorCampo1&…&nombreCampoN=valorCampoN` (pág. 6); el último va sin `&` (`separador=false` en el ejemplo Java) | Un `&` final, `;`, un salto de línea, espacios alrededor de `=` o codificar como URL: todo la cambia (40 a 44) | `=` y `&` sin espacios, sin `&` final y sin codificar. No usar `getValorCampoEncoded` |
| **Nombres de campo** | «Un valor constante tal y como se describe en el XML del diseño de registro» (pág. 6) | `IdEmisorFactura` o `FechaHoraUsoGenRegistro` la cambian (45 y 46) | Copiar los nombres del XSD; no fiarse de los nombres de las variables del ejemplo |
| **Valores sensibles a mayúsculas** | El mismo texto del XML (pág. 6) | `f1` o `89890001k` la cambian (47 y 48) | No normalizar las mayúsculas al calcular; normalizar, si acaso, al guardar el dato |
| **Copiar del PDF** | Las cadenas y las huellas salen partidas en varias líneas (págs. 10-12) | Un salto de línea copiado o una comilla tipográfica la cambian (49 a 51) | Los datos de prueba se pegan unidos; `huellas.mjs` y `huellas.jsh` ya los tienen así |
| **Formato de salida** | Hexadecimal, mayúsculas, 64 caracteres (pág. 9) | En minúsculas no coincide como texto (52) y, al encadenarla, cambia la huella siguiente (53). Base64 no vale (54) | `toUpperCase()` en Node. En Java, `"%02X"` o `HexFormat.of().withUpperCase()`. Validar con `^[0-9A-F]{64}$` |
| **Codificación** | UTF-8 (pág. 7) | Con texto solo ASCII, ISO-8859-1 da lo mismo (55), pero UTF-16 no (56). Con «Nº» o «Ñ», ISO-8859-1 y UTF-8 dan huellas distintas (57 y 58) | `getBytes(StandardCharsets.UTF_8)` siempre, nunca `getBytes()` a secas: antes del JDK 18, en Windows depende del juego de caracteres del sistema |
| **Huella mal calculada** | El registro queda «Aceptado con errores» (pág. 13) | No se ha probado | Una huella mal calculada no hace fallar el envío: la aplicación debe leer el estado de cada registro y tratar `AceptadoConErrores` como un error de la cadena |

## 8. Lo que no he podido comprobar

- **Ejecutar `huellas.jsh`**: en el equipo no hay JDK. Está revisado a mano, sus literales coinciden con los de Node y su lógica es la misma que la de `huellas.mjs`. Lo que digo de `String.trim()`, `strip()`, `BigDecimal.toString()`, `OffsetDateTime#toString()`, el patrón `XXX` frente a `xxx` y `String.format` con locale sale de la documentación del JDK: no lo he ejecutado.
- **Cómo trata la AEAT los ceros a la derecha**: el documento dice que `123.1` y `123.10` son «igualmente válidos», pero dan huellas distintas. No se sabe si la AEAT calcula sobre el texto literal del XML, si normaliza o si prueba varias formas.
- **Los registros de evento**: el documento da los campos (págs. 5-6) pero ningún ejemplo con huella.
- **Los formatos en el XSD y el diseño de registro**: si el XSD admite `Z`, milisegundos o importes sin decimales. Los XSD piden certificado y el diseño de registro está pendiente (M0, punto 2). Esto importa en Canarias, donde en invierno el huso es +00:00.
  - *Resuelto después, en el punto 2* ([`02-documentos.md`](02-documentos.md) §4.3): los XSD se descargan sin certificado. Los importes son `(\+|-)?\d{1,12}(\.\d{0,2})?`, así que `12.1` y `12.10` son válidos los dos. `FechaHoraHusoGenRegistro` es `xs:dateTime`, pero la AEAT exige el desfase horario (errores 1244 y 2004). El registro de ejemplo de la AEAT (`m0/aeat/ejemplos/ejemploRegistro.xml`) escribe `41.4` y `241.4`, sin ceros a la derecha, y su huella se reproduce en `huellas.mjs` (caso 4).
- **Qué entiende la AEAT por «espacios»**: si quita también los espacios duros o el BOM, como JS, o solo los de U+0000 a U+0020, como Java.

## 9. Propuestas para otros puntos del M0

- **Para el punto 1 (entorno de pruebas)**: enviar tres altas iguales salvo en `ImporteTotal`:
  - (a) XML `123.1` y huella sobre `123.1`;
  - (b) XML `123.10` y huella sobre `123.10`;
  - (c) XML `123.1` y huella sobre `123.10`.

  Anotar si cada una sale `Correcto` o `AceptadoConErrores`. Lo mismo con un `FechaHoraHusoGenRegistro` en `Z` frente a `+00:00`.
- **Fila propuesta para la tabla de resultados de `m0-validacion.md`** (no la he tocado):
  `| 3 | Huellas de los ejemplos oficiales | Coinciden las tres con Node; el script de Java está pendiente de ejecutar | 14-12-2026 | Documento de la huella v0.1.2; scripts en m0/; falta probar en la AEAT los ceros a la derecha (12.1 frente a 12.10) |`

## 10. Archivos

En el proyecto, carpeta [`m0/`](../../m0/):

- `huellas.mjs`: **comprobado**; `node huellas.mjs` sale con código 0. Después se le añadió el caso 4, el registro de ejemplo de la AEAT.
- `huellas.jsh`: **pendiente de ejecutar**; `jshell huellas.jsh`. Tiene los tres casos del documento, no el 4.
- `experimentos-huella.mjs`: los experimentos de la tabla 6. Se ejecuta con `node experimentos-huella.mjs` e imprime la tabla en Markdown con todas las cadenas.

El PDF, la página índice, las cabeceras HTTP y la imagen del código Java (`img-102.png`) se descargaron en la carpeta de trabajo, que no se conserva. El PDF se puede volver a bajar de la URL de la §1 y comprobar con su SHA-256.
