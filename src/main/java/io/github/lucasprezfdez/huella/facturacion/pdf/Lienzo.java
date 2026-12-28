package io.github.lucasprezfdez.huella.facturacion.pdf;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.state.RenderingMode;

/**
 * Lo justo para componer una factura en A4 con PDFBox. Mide en puntos y {@code y} crece hacia abajo, desde el borde
 * superior.
 */
public final class Lienzo implements AutoCloseable {

    public static final float ANCHO = PDRectangle.A4.getWidth();
    public static final float ALTO = PDRectangle.A4.getHeight();
    private static final float MM = 72 / 25.4f;
    private static final String FUENTE = "/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf"; // viene con PDFBox

    private final PDDocument documento = new PDDocument();
    private final PDType0Font fuente;
    private PDPageContentStream pagina;

    public Lienzo(String titulo) {
        try (var ttf = PDDocument.class.getResourceAsStream(FUENTE)) {
            fuente = PDType0Font.load(documento, ttf);
            documento.getDocumentInformation().setTitle(titulo);
            documento.getDocumentInformation().setCreator("huella");
            documento.getDocumentCatalog().setLanguage("es-ES");
            nuevaPagina();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static float mm(float milimetros) {
        return milimetros * MM;
    }

    public void nuevaPagina() {
        hacer(() -> {
            if (pagina != null) {
                pagina.close();
            }
            var nueva = new PDPage(PDRectangle.A4);
            documento.addPage(nueva);
            pagina = new PDPageContentStream(documento, nueva);
        });
    }

    public void texto(float x, float y, float cuerpo, Color color, String texto) {
        escribir(x, y, cuerpo, color, false, texto);
    }

    /** La fuente que trae PDFBox no tiene negrita: se engorda el trazo. */
    public void negrita(float x, float y, float cuerpo, Color color, String texto) {
        escribir(x, y, cuerpo, color, true, texto);
    }

    public void textoALaDerecha(float derecha, float y, float cuerpo, Color color, String texto) {
        escribir(derecha - ancho(texto, cuerpo), y, cuerpo, color, false, texto);
    }

    public void negritaALaDerecha(float derecha, float y, float cuerpo, Color color, String texto) {
        escribir(derecha - ancho(texto, cuerpo), y, cuerpo, color, true, texto);
    }

    public void linea(float x1, float x2, float y, float grosor, Color color) {
        hacer(() -> {
            pagina.setStrokingColor(color);
            pagina.setLineWidth(grosor);
            pagina.moveTo(x1, ALTO - y);
            pagina.lineTo(x2, ALTO - y);
            pagina.stroke();
        });
    }

    /** Dibuja el QR con cuadros, no con una imagen: se ve nítido a cualquier tamaño. */
    public void qr(float x, float y, float lado, String url) {
        var dibujo = CodigoQr.dibujo(url);
        float modulo = lado / dibujo.getWidth();
        hacer(() -> {
            pagina.setNonStrokingColor(Color.BLACK);
            for (int fila = 0; fila < dibujo.getHeight(); fila++) {
                for (int columna = 0; columna < dibujo.getWidth(); columna++) {
                    int desde = columna;
                    while (columna < dibujo.getWidth() && dibujo.get(columna, fila)) {
                        columna++;
                    }
                    if (columna > desde) {
                        pagina.addRect(x + desde * modulo, ALTO - y - (fila + 1) * modulo, (columna - desde) * modulo, modulo);
                    }
                }
            }
            pagina.fill();
        });
    }

    public float ancho(String texto, float cuerpo) {
        try {
            return fuente.getStringWidth(imprimible(texto)) / 1000 * cuerpo;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Parte un texto en renglones que caben en un ancho. Una palabra más larga que el renglón se corta. */
    public List<String> renglones(String texto, float cuerpo, float ancho) {
        var renglones = new ArrayList<String>();
        var actual = new StringBuilder();
        for (String palabra : texto.strip().split("\\s+")) {
            String resto = palabra;
            if (!actual.isEmpty() && ancho(actual + " " + resto, cuerpo) > ancho) {
                renglones.add(actual.toString());
                actual.setLength(0);
            }
            while (ancho(resto, cuerpo) > ancho) {
                int corte = resto.length();
                while (corte > 1 && ancho(resto.substring(0, corte), cuerpo) > ancho) {
                    corte = resto.offsetByCodePoints(corte, -1);
                }
                corte = Math.max(corte, resto.offsetByCodePoints(0, 1));
                renglones.add(resto.substring(0, corte));
                resto = resto.substring(corte);
            }
            actual.append(actual.isEmpty() ? "" : " ").append(resto);
        }
        renglones.add(actual.toString());
        return renglones;
    }

    /** Cierra el documento con un pie en cada página. */
    public byte[] terminar(String pie, float margen, Color color) {
        hacer(() -> {
            pagina.close();
            int total = documento.getNumberOfPages();
            for (int i = 0; i < total; i++) {
                pagina = new PDPageContentStream(documento, documento.getPage(i), PDPageContentStream.AppendMode.APPEND, true, true);
                linea(margen, ANCHO - margen, ALTO - 44, 0.5f, color);
                texto(margen, ALTO - 30, 7.5f, color, pie);
                textoALaDerecha(ANCHO - margen, ALTO - 30, 7.5f, color, "Página " + (i + 1) + " de " + total);
                pagina.close();
            }
            pagina = null;
        });
        var salida = new ByteArrayOutputStream();
        hacer(() -> documento.save(salida));
        return salida.toByteArray();
    }

    @Override
    public void close() {
        hacer(documento::close);
    }

    private void escribir(float x, float y, float cuerpo, Color color, boolean negrita, String texto) {
        hacer(() -> {
            pagina.beginText();
            pagina.setFont(fuente, cuerpo);
            pagina.setNonStrokingColor(color);
            pagina.setStrokingColor(color);
            pagina.setLineWidth(cuerpo / 28);
            pagina.setRenderingMode(negrita ? RenderingMode.FILL_STROKE : RenderingMode.FILL);
            pagina.newLineAtOffset(x, ALTO - y);
            pagina.showText(imprimible(texto));
            pagina.endText();
        });
    }

    /** La fuente no tiene todos los caracteres, por ejemplo los emojis. Los que faltan salen como «?». */
    private String imprimible(String texto) {
        var salida = new StringBuilder();
        texto.codePoints().forEach(c -> {
            String letra = Character.toString(c);
            try {
                fuente.encode(letra);
                salida.append(letra);
            } catch (IOException | IllegalArgumentException e) {
                salida.append('?');
            }
        });
        return salida.toString();
    }

    private interface Paso {
        void dar() throws IOException;
    }

    private static void hacer(Paso paso) {
        try {
            paso.dar();
        } catch (IOException e) {
            throw new UncheckedIOException("No se ha podido componer el PDF", e);
        }
    }
}
