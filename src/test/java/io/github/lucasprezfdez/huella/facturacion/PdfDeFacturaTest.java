package io.github.lucasprezfdez.huella.facturacion;

import static io.github.lucasprezfdez.huella.Escenario.linea;
import static org.assertj.core.api.Assertions.assertThat;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import io.github.lucasprezfdez.huella.Api;
import io.github.lucasprezfdez.huella.Datos;
import io.github.lucasprezfdez.huella.Escenario;
import io.github.lucasprezfdez.huella.RelojDePrueba;
import io.github.lucasprezfdez.huella.TestDeAplicacion;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@TestDeAplicacion
class PdfDeFacturaTest {

    @Autowired Api api;
    @Autowired Datos datos;
    @Autowired RelojDePrueba reloj;

    private Escenario e;

    private record Pdf(String texto, int paginas, String qr) { }

    @BeforeEach
    void preparar() {
        reloj.fijar("2026-12-28T12:00:00");
        e = new Escenario(api, datos);
    }

    @AfterEach
    void soltarElReloj() {
        reloj.soltar();
    }

    @Test
    void unaFacturaCompletaLlevaSusDatosYUnQrQueSeLee() throws Exception {
        var id = e.emitida(e.completa("15", linea("1000", "1.5", "21"), linea("2", "50", "10")));
        var pdf = pdf("completa", id);
        assertThat(pdf.texto()).contains("QR tributario:", "Demostración. Sin validez fiscal", "Factura", "F-2026-000001", "28/12/2026",
                "Empresa de prueba", "Cliente de prueba", "NIF 89890002E", "Calle Real, 2, 15001 A Coruña",
                "1.500,00 €", "315,00 €", "Total factura", "1.925,00 €", "Retención de IRPF, 15 % de 1.600,00 €", "-240,00 €", "Total a pagar", "1.685,00 €");
        assertThat(pdf.texto()).doesNotContainIgnoringCase("verificable").doesNotContain("VERI*FACTU");
        String nif = e.ver(id).leer("$.emisor.nif");
        assertThat(pdf.qr()).isEqualTo("https://prewww2.aeat.es/wlpl/TIKE-CONT/ValidarQR?nif=" + nif + "&numserie=F-2026-000001&fecha=28-12-2026&importe=1925.00");
    }

    @Test
    void muchasLineasOcupanVariasPaginasSinPerderNinguna() throws Exception {
        String larga = "Descripción larga que ocupa varios renglones de la tabla, con eñes, el símbolo € y un emoji 😀. ".repeat(2);
        var lineas = IntStream.rangeClosed(1, 60).mapToObj(i -> linea("1", "1", "21").replace("Trabajo", "Concepto " + i + ". " + larga)).toArray(String[]::new);
        var pdf = pdf("larga", e.emitida(e.completa("0", lineas)));
        assertThat(pdf.paginas()).isGreaterThan(2);
        assertThat(pdf.texto()).contains("Página 1 de " + pdf.paginas(), "72,60 €").doesNotContain("Total a pagar");
        assertThat(IntStream.rangeClosed(1, 60)).allSatisfy(i -> assertThat(pdf.texto()).contains("Concepto " + i + "."));
    }

    @Test
    void laSimplificadaVaSinClienteYLaRectificativaDiceAQuienCorrige() throws Exception {
        var simple = e.emitida(e.simplificada(linea("1", "10", "21")));
        assertThat(pdf("simplificada", simple).texto()).contains("Factura simplificada").doesNotContain("Cliente");
        var abono = api.crear(e.administrador, e.ruta + "/facturas/" + simple + "/rectificar", e.rectificativa("R5", e.rectificativaSimplificada));
        assertThat(api.get(e.administrador, e.ruta + "/facturas/" + abono + "/pdf").estado()).as("un borrador no tiene PDF").isEqualTo(409);
        assertThat(e.emitir(abono).estado()).isEqualTo(200);
        assertThat(api.post(e.administrador, e.ruta + "/facturas/" + abono + "/anular", null).estado()).isEqualTo(200);
        assertThat(pdf("rectificativa", abono).texto()).contains("Factura rectificativa simplificada", "S-2026-000001, del 28/12/2026", "Devolución", "-12,10 €", "ANULADA");
    }

    private Pdf pdf(String nombre, UUID factura) throws Exception {
        byte[] bytes = api.descargar(e.administrador, e.ruta + "/facturas/" + factura + "/pdf");
        try (var documento = Loader.loadPDF(bytes)) {
            var imagen = new PDFRenderer(documento).renderImageWithDPI(0, 150);
            // Para mirar el diseño en local. La CI no las publica: llevan NIF generados.
            ImageIO.write(imagen, "png", Files.createDirectories(Path.of("target/pdf")).resolve(nombre + ".png").toFile());
            int[] pixeles = imagen.getRGB(0, 0, imagen.getWidth(), imagen.getHeight(), null, 0, imagen.getWidth());
            var qr = new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(imagen.getWidth(), imagen.getHeight(), pixeles))));
            return new Pdf(new PDFTextStripper().getText(documento), documento.getNumberOfPages(), qr.getText());
        }
    }
}
