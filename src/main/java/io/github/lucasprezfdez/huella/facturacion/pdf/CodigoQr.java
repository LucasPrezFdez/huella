package io.github.lucasprezfdez.huella.facturacion.pdf;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/** El QR de la factura (orden HAC/1177/2024, art. 21, y especificación del QR v0.5.0 de la AEAT). */
public final class CodigoQr {

    /** El cotejo de pruebas de la AEAT. huella nunca apunta al de producción. */
    private static final String COTEJO = "https://prewww2.aeat.es/wlpl/TIKE-CONT/ValidarQR";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd-MM-uuuu");

    private CodigoQr() {
    }

    public static String url(String nif, String numSerie, LocalDate fecha, String importe) {
        return COTEJO + "?nif=" + codificar(nif) + "&numserie=" + codificar(numSerie) + "&fecha=" + FECHA.format(fecha)
                + "&importe=" + codificar(importe);
    }

    /** Sin margen: el espacio en blanco de alrededor lo deja quien lo dibuja. */
    static BitMatrix dibujo(String url) {
        try {
            return new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 0, 0,
                    Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M, EncodeHintType.MARGIN, 0));
        } catch (WriterException e) {
            throw new IllegalStateException("La URL no cabe en un QR", e);
        }
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }
}
