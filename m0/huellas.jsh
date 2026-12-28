// huellas.jsh: reproduce en Java (jshell) las tres huellas de los ejemplos oficiales de VERI*FACTU.
//
// *** PENDIENTE DE EJECUTAR ***
// Escrito y revisado a mano el 14-12-2026, pero no se ha ejecutado: en el equipo no hay JDK.
// Su gemelo huellas.mjs (Node) sí está comprobado y da las tres huellas oficiales.
// Cuando se ejecute, cambia esta cabecera por «COMPROBADO el <fecha> con JDK <versión>».
//
// Fuente: AEAT, «Detalle de las especificaciones técnicas para generación de la huella
// o hash de los registros de facturación», versión 0.1.2, de 27-08-2024
// (§3 datos de entrada, págs. 5-7; §4 ejemplo en Java, pág. 8; §5 salida, pág. 9; §6 ejemplos, págs. 10-12).
// https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Veri-Factu_especificaciones_huella_hash_registros.pdf
// El 14-12-2026 la página índice de la AEAT sigue enlazando la v0.1.2: no hay versión más reciente.
//
// Ejecutar:  jshell huellas.jsh     (pensado para JDK 9 o superior; no necesita librerías)
// Debe imprimir «OK» seis veces (cadena y huella de cada caso) y terminar con
// «Las tres huellas coinciden con el documento.».
//
// La clase GeneradorHuella copia la del §4 del documento, con estos cambios:
//  - new Base16(false).encodeAsString(...) es de Apache Commons Codec (1.15 o superior), que jshell
//    no trae. Se sustituye por un bucle con "%02X", que da hexadecimal en mayúsculas igual que
//    Base16(false). Con JDK 17 o superior también vale HexFormat.of().withUpperCase().formatHex(...).
//  - Se omite getValorCampoEncoded: el documento lo incluye pero no lo usa, y codificar los valores
//    como URL («/» pasa a «%2F», «+» a «%2B», «:» a «%3A») cambia la huella.
//  - Se omite calcularHuellaAlta(..., Date fechaExpedicion, ...) porque llama a formatea(), que el
//    documento no define. Aquí la fecha se pasa ya como texto dd-MM-aaaa, como en los ejemplos.
//  - El parámetro fechaHoraUsoRegistro del documento se llama aquí fechaHoraHusoRegistro. Es solo el
//    nombre de la variable: el nombre del campo sigue siendo "FechaHoraHusoGenRegistro".
//  - Se añade getReferenciaRegistroAnulacion, que el documento no trae, con los campos y el orden
//    del §3 b) (pág. 5), para el caso 3.
// Los textos que se imprimen van sin tildes (o con un escape Unicode) para no depender de la
// codificación con que jshell lea el archivo. Ojo: en Java no se puede escribir una barra invertida
// seguida de «u» ni siquiera en un comentario, porque el compilador la trata como un escape.

class GeneradorHuella {

    public static String getHashVerifactu(String msg) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(msg.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(64);
            for (byte b : hash) {
                hex.append(String.format("%02X", b & 0xff));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalArgumentException("Error al generar la huella SHA", e);
        }
    }

    public static String getReferenciaRegistroAlta(String nifEmisor, String numFacturaSerie, String fechaExpedicion,
            String tipoFactura, String cuotaTotal, String importeTotal, String huellaAnterior,
            String fechaHoraHusoRegistro) {
        StringBuilder sb = new StringBuilder();
        return sb.append(getValorCampo("IDEmisorFactura", nifEmisor, true))
                .append(getValorCampo("NumSerieFactura", numFacturaSerie, true))
                .append(getValorCampo("FechaExpedicionFactura", fechaExpedicion, true))
                .append(getValorCampo("TipoFactura", tipoFactura, true))
                .append(getValorCampo("CuotaTotal", cuotaTotal, true))
                .append(getValorCampo("ImporteTotal", importeTotal, true))
                .append(getValorCampo("Huella", huellaAnterior, true))
                .append(getValorCampo("FechaHoraHusoGenRegistro", fechaHoraHusoRegistro, false)).toString();
    }

    public static String getReferenciaRegistroAnulacion(String nifEmisorAnulada, String numFacturaSerieAnulada,
            String fechaExpedicionAnulada, String huellaAnterior, String fechaHoraHusoRegistro) {
        StringBuilder sb = new StringBuilder();
        return sb.append(getValorCampo("IDEmisorFacturaAnulada", nifEmisorAnulada, true))
                .append(getValorCampo("NumSerieFacturaAnulada", numFacturaSerieAnulada, true))
                .append(getValorCampo("FechaExpedicionFacturaAnulada", fechaExpedicionAnulada, true))
                .append(getValorCampo("Huella", huellaAnterior, true))
                .append(getValorCampo("FechaHoraHusoGenRegistro", fechaHoraHusoRegistro, false)).toString();
    }

    public static String getValorCampo(String nombre, String valor, boolean separador) {
        String campo = nombre + "=" + ((valor == null) ? "" : valor.trim());
        if (separador)
            return campo + "&";
        else
            return campo;
    }
}

class Huellas {

    // Cadenas y huellas copiadas del documento (págs. 10, 11 y 12). En el PDF salen partidas en
    // varias líneas; aquí van unidas, sin saltos de línea ni espacios.
    static final String CADENA_1 = "IDEmisorFactura=89890001K&NumSerieFactura=12345678/G33&FechaExpedicionFactura=01-01-2024&TipoFactura=F1&CuotaTotal=12.35&ImporteTotal=123.45&Huella=&FechaHoraHusoGenRegistro=2024-01-01T19:20:30+01:00";
    static final String HUELLA_1 = "3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60";
    static final String CADENA_2 = "IDEmisorFactura=89890001K&NumSerieFactura=12345679/G34&FechaExpedicionFactura=01-01-2024&TipoFactura=F1&CuotaTotal=12.35&ImporteTotal=123.45&Huella=3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60&FechaHoraHusoGenRegistro=2024-01-01T19:20:35+01:00";
    static final String HUELLA_2 = "F7B94CFD8924EDFF273501B01EE5153E4CE8F259766F88CF6ACB8935802A2B97";
    static final String CADENA_3 = "IDEmisorFacturaAnulada=89890001K&NumSerieFacturaAnulada=12345679/G34&FechaExpedicionFacturaAnulada=01-01-2024&Huella=F7B94CFD8924EDFF273501B01EE5153E4CE8F259766F88CF6ACB8935802A2B97&FechaHoraHusoGenRegistro=2024-01-01T19:20:40+01:00";
    static final String HUELLA_3 = "177547C0D57AC74748561D054A9CEC14B4C4EA23D1BEFD6F2E69E3A388F90C68";

    static int fallos = 0;

    // Compara carácter a carácter y, si difieren, enseña dónde.
    static void comprobar(String nombre, String obtenido, String esperado) {
        int n = Math.min(obtenido.length(), esperado.length());
        int i = 0;
        while (i < n && obtenido.charAt(i) == esperado.charAt(i)) {
            i++;
        }
        if (i == n && obtenido.length() == esperado.length()) {
            System.out.println("  OK     " + nombre + " (" + obtenido.length() + " caracteres)");
        } else {
            fallos++;
            System.out.println("  FALLO  " + nombre + ": difieren desde la posicion " + i);
            System.out.println("         obtenido: " + trozo(obtenido, i));
            System.out.println("         esperado: " + trozo(esperado, i));
        }
    }

    static String trozo(String s, int i) {
        return s.substring(Math.max(0, i - 10), Math.min(s.length(), i + 20));
    }

    static void caso(String titulo, String cadena, String cadenaOficial, String huellaOficial) {
        String huella = GeneradorHuella.getHashVerifactu(cadena);
        System.out.println(titulo);
        System.out.println("  cadena: " + cadena);
        System.out.println("  huella: " + huella);
        comprobar("cadena", cadena, cadenaOficial);
        comprobar("huella", huella, huellaOficial);
        if (!huella.matches("[0-9A-F]{64}")) {
            fallos++;
            System.out.println("  FALLO  la huella no tiene 64 caracteres hexadecimales en mayusculas");
        }
    }

    static void ejecutar() {
        // Caso 1 (§6.1, pág. 10): primer registro, alta. Huella anterior sin contenido: null da «Huella=».
        String c1 = GeneradorHuella.getReferenciaRegistroAlta("89890001K", "12345678/G33", "01-01-2024",
                "F1", "12.35", "123.45", null, "2024-01-01T19:20:30+01:00");
        caso("Caso 1: alta, primer registro", c1, CADENA_1, HUELLA_1);
        String h1 = GeneradorHuella.getHashVerifactu(c1);

        // Caso 2 (§6.2, pág. 11): alta encadenada; su huella anterior es la calculada en el caso 1.
        String c2 = GeneradorHuella.getReferenciaRegistroAlta("89890001K", "12345679/G34", "01-01-2024",
                "F1", "12.35", "123.45", h1, "2024-01-01T19:20:35+01:00");
        caso("Caso 2: alta encadenada", c2, CADENA_2, HUELLA_2);
        String h2 = GeneradorHuella.getHashVerifactu(c2);

        // Caso 3 (§6.3, pág. 12): anulación de la factura del caso 2; su huella anterior es la del caso 2.
        String c3 = GeneradorHuella.getReferenciaRegistroAnulacion("89890001K", "12345679/G34", "01-01-2024",
                h2, "2024-01-01T19:20:40+01:00");
        caso("Caso 3: anulaci\u00f3n encadenada", c3, CADENA_3, HUELLA_3);

        System.out.println();
        System.out.println(fallos == 0 ? "Las tres huellas coinciden con el documento."
                : fallos + " comprobaciones fallidas.");
    }
}

Huellas.ejecutar();

/exit
