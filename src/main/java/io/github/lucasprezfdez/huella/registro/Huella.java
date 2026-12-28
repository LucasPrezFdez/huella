package io.github.lucasprezfdez.huella.registro;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** La huella oficial: SHA-256 de los campos en el orden de la especificación v0.1.2 de la AEAT, §3. */
final class Huella {

    private Huella() {
    }

    static String deAlta(String emisor, String numSerie, String fecha, String tipo, String cuota, String total, String anterior,
            String generado) {
        return sha256("IDEmisorFactura=" + limpio(emisor) + "&NumSerieFactura=" + limpio(numSerie) + "&FechaExpedicionFactura=" + limpio(fecha)
                + "&TipoFactura=" + limpio(tipo) + "&CuotaTotal=" + limpio(cuota) + "&ImporteTotal=" + limpio(total)
                + "&Huella=" + limpio(anterior) + "&FechaHoraHusoGenRegistro=" + limpio(generado));
    }

    static String deAnulacion(String emisor, String numSerie, String fecha, String anterior, String generado) {
        return sha256("IDEmisorFacturaAnulada=" + limpio(emisor) + "&NumSerieFacturaAnulada=" + limpio(numSerie)
                + "&FechaExpedicionFacturaAnulada=" + limpio(fecha) + "&Huella=" + limpio(anterior)
                + "&FechaHoraHusoGenRegistro=" + limpio(generado));
    }

    static String sha256(String texto) {
        try {
            var bytes = MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().withUpperCase().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Todas las JVM tienen SHA-256", e);
        }
    }

    private static String limpio(String valor) {
        return valor == null ? "" : valor.trim(); // trim y no strip: es lo que usa el ejemplo de la AEAT
    }
}
