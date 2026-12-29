package io.github.lucasprezfdez.huella.facturacion;

import io.github.lucasprezfdez.huella.comun.Importe;
import io.github.lucasprezfdez.huella.comun.web.OperacionNoPermitida;
import io.github.lucasprezfdez.huella.facturacion.pdf.CodigoQr;
import io.github.lucasprezfdez.huella.facturacion.pdf.Lienzo;
import java.awt.Color;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * La factura en PDF, con los datos de los arts. 6 y 7 del RD 1619/2012. No lleva la frase «Factura verificable en la sede
 * electrónica de la AEAT», porque la 1.0.0 no envía los registros.
 */
final class PdfDeFactura {

    static final String AVISO = "Demostración. Sin validez fiscal";

    private static final Locale ES = Locale.of("es", "ES");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private static final Color TINTA = new Color(0x15, 0x1B, 0x23);
    private static final Color GRIS = new Color(0x55, 0x60, 0x6E);
    private static final Color RAYA = new Color(0xC5, 0xCC, 0xD4);
    private static final Color SELLO = new Color(0x9A, 0x2F, 0x1C);
    private static final float MARGEN = 48;
    private static final float DERECHA = Lienzo.ANCHO - MARGEN;
    private static final float CUERPO = 9;
    private static final float RENGLON = 12.5f;
    private static final float FONDO = Lienzo.ALTO - 60;
    /** Borde derecho de cantidad, precio, descuento, IVA e importe. */
    private static final float[] COLUMNAS = {318, 390, 430, 470, DERECHA};
    private static final float ANCHO_DESCRIPCION = 215;

    private final Factura f;
    private final Factura rectificada;
    private final Lienzo hoja;
    private float y;

    private PdfDeFactura(Factura factura, Factura rectificada, Lienzo hoja) {
        this.f = factura;
        this.rectificada = rectificada;
        this.hoja = hoja;
    }

    static byte[] de(Factura factura, Factura rectificada) {
        if (factura.getNumSerie() == null) {
            throw new OperacionNoPermitida("Un borrador no tiene PDF: emítelo antes");
        }
        try (var hoja = new Lienzo(titulo(factura) + " " + factura.getNumSerie())) {
            return new PdfDeFactura(factura, rectificada, hoja).componer();
        }
    }

    private byte[] componer() {
        cabecera();
        partes();
        lineas();
        totales();
        return hoja.terminar(f.getNumSerie() + " · Hecha con huella, un proyecto de demostración que no envía registros a la AEAT.", MARGEN, GRIS);
    }

    private static String titulo(Factura f) {
        return switch (f.getTipo()) {
            case F1 -> "Factura";
            case F2 -> "Factura simplificada";
            case R1, R4 -> "Factura rectificativa";
            case R5 -> "Factura rectificativa simplificada";
        };
    }

    /** El QR va lo primero, arriba a la izquierda, con al menos 6 mm en blanco alrededor. */
    private void cabecera() {
        float lado = Lienzo.mm(35);
        hoja.texto(MARGEN, 46, 10, TINTA, "QR tributario:");
        hoja.qr(MARGEN, 46 + Lienzo.mm(6), lado, CodigoQr.url(f.getEmisorNif().valor(), f.getNumSerie(), f.getFechaExpedicion(), f.getTotal().toString()));
        float bajoElQr = 46 + Lienzo.mm(6) + lado + Lienzo.mm(6) + 6;
        hoja.negrita(MARGEN, bajoElQr, 10, SELLO, AVISO);

        float x = MARGEN + lado + Lienzo.mm(12);
        hoja.negrita(x, 76, 20, TINTA, titulo(f));
        hoja.linea(x, DERECHA, 88, 0.8f, TINTA);
        float fila = 106;
        fila = dato(x, fila, "Número", f.getNumSerie());
        fila = dato(x, fila, "Fecha de expedición", FECHA.format(f.getFechaExpedicion()));
        if (f.getFechaOperacion() != null) {
            fila = dato(x, fila, "Fecha de la operación", FECHA.format(f.getFechaOperacion()));
        }
        if (f.getVencimiento() != null) {
            fila = dato(x, fila, "Vencimiento", FECHA.format(f.getVencimiento()));
        }
        if (rectificada != null) {
            fila = dato(x, fila, "Rectifica a", rectificada.getNumSerie() + ", del " + FECHA.format(rectificada.getFechaExpedicion()));
            fila = dato(x, fila, "Motivo", f.getMotivo());
        }
        if (f.getSerie().getTipo() == Serie.Tipo.PRUEBAS) {
            fila = dato(x, fila, "Serie", "De pruebas");
        }
        if (f.getEstado() == Factura.Estado.ANULADA) {
            hoja.negrita(x, fila + 6, 13, SELLO, "ANULADA");
            fila += 20;
        }
        y = Math.max(bajoElQr, fila) + 26;
    }

    private float dato(float x, float fila, String nombre, String valor) {
        hoja.texto(x, fila, CUERPO, GRIS, nombre);
        for (String renglon : hoja.renglones(valor, CUERPO, DERECHA - x - 105)) {
            hoja.texto(x + 105, fila, CUERPO, TINTA, renglon);
            fila += RENGLON;
        }
        return fila + 2;
    }

    private void partes() {
        float mitad = MARGEN + (DERECHA - MARGEN) / 2;
        float ancho = mitad - MARGEN - 20;
        float fin = parte(MARGEN, ancho, "Emisor", f.getEmisorNombre(), f.getEmisorNif().valor(), f.getEmisorDireccion());
        if (f.getClienteNif() != null) {
            fin = Math.max(fin, parte(mitad, ancho, "Cliente", f.getClienteNombre(), f.getClienteNif().valor(), f.getClienteDireccion()));
        }
        y = fin + 18;
    }

    private float parte(float x, float ancho, String papel, String nombre, String nif, String direccion) {
        float fila = y;
        hoja.texto(x, fila, 8, GRIS, papel);
        fila += RENGLON + 1;
        for (String renglon : hoja.renglones(nombre, CUERPO, ancho)) {
            hoja.negrita(x, fila, CUERPO, TINTA, renglon);
            fila += RENGLON;
        }
        hoja.texto(x, fila, CUERPO, TINTA, "NIF " + nif);
        fila += RENGLON;
        for (String renglon : hoja.renglones(direccion, CUERPO, ancho)) {
            hoja.texto(x, fila, CUERPO, TINTA, renglon);
            fila += RENGLON;
        }
        return fila;
    }

    private void lineas() {
        encabezado();
        for (var linea : f.getLineas()) {
            List<String> descripcion = hoja.renglones(linea.descripcion(), CUERPO, ANCHO_DESCRIPCION);
            if (y + descripcion.size() * RENGLON > FONDO) {
                hoja.nuevaPagina();
                y = 60;
                encabezado();
            }
            hoja.textoALaDerecha(COLUMNAS[0], y, CUERPO, TINTA, numero(linea.cantidad(), 0, 3));
            hoja.textoALaDerecha(COLUMNAS[1], y, CUERPO, TINTA, numero(linea.precio(), 2, 6));
            hoja.textoALaDerecha(COLUMNAS[2], y, CUERPO, TINTA, linea.descuento().signum() == 0 ? "–" : numero(linea.descuento(), 0, 2) + " %");
            hoja.textoALaDerecha(COLUMNAS[3], y, CUERPO, TINTA, numero(linea.tipoIva(), 0, 2) + " %");
            hoja.textoALaDerecha(COLUMNAS[4], y, CUERPO, TINTA, euros(linea.importe()));
            for (String renglon : descripcion) {
                hoja.texto(MARGEN, y, CUERPO, TINTA, renglon);
                y += RENGLON;
            }
            hoja.linea(MARGEN, DERECHA, y - 3, 0.4f, RAYA);
            y += 11;
        }
    }

    private void encabezado() {
        hoja.texto(MARGEN, y, 8, GRIS, "Descripción");
        String[] nombres = {"Cantidad", "Precio sin IVA", "Dto.", "IVA", "Importe"};
        for (int i = 0; i < nombres.length; i++) {
            hoja.textoALaDerecha(COLUMNAS[i], y, 8, GRIS, nombres[i]);
        }
        hoja.linea(MARGEN, DERECHA, y + 6, 0.8f, TINTA);
        y += 21;
    }

    private void totales() {
        var totales = f.totales();
        float alto = (totales.desgloses().size() + 6) * RENGLON + 64;
        if (y + alto > FONDO) {
            hoja.nuevaPagina();
            y = 60;
        }
        y += 10;
        float[] x = {350, 440, DERECHA};
        hoja.textoALaDerecha(x[0], y, 8, GRIS, "Tipo de IVA");
        hoja.textoALaDerecha(x[1], y, 8, GRIS, "Base imponible");
        hoja.textoALaDerecha(x[2], y, 8, GRIS, "Cuota de IVA");
        y += RENGLON + 1;
        for (var d : totales.desgloses()) {
            hoja.textoALaDerecha(x[0], y, CUERPO, TINTA, numero(d.tipoIva(), 0, 2) + " %");
            hoja.textoALaDerecha(x[1], y, CUERPO, TINTA, euros(d.base()));
            hoja.textoALaDerecha(x[2], y, CUERPO, TINTA, euros(d.cuota()));
            y += RENGLON;
        }
        y += 4;
        hoja.linea(300, DERECHA, y - 6, 0.8f, TINTA);
        y += 12;
        boolean conRetencion = f.getRetencion().signum() != 0;
        total("Total factura", totales.total(), !conRetencion);
        if (conRetencion) {
            total("Retención de IRPF, " + numero(f.getRetencion(), 0, 2) + " % de " + euros(totales.base()), Importe.CERO.menos(totales.retencion()), false);
            total("Total a pagar", totales.aPagar(), true);
        }
    }

    private void total(String nombre, Importe importe, boolean destacado) {
        if (destacado) {
            y += 4;
            hoja.negrita(300, y, 13, TINTA, nombre);
            hoja.negritaALaDerecha(DERECHA, y, 13, TINTA, euros(importe));
        } else {
            hoja.texto(300, y, CUERPO, TINTA, nombre);
            hoja.textoALaDerecha(DERECHA, y, CUERPO, TINTA, euros(importe));
        }
        y += RENGLON + 5;
    }

    private static String euros(Importe importe) {
        return numero(importe.valor(), 2, 2) + " €";
    }

    private static String numero(BigDecimal valor, int minimo, int maximo) {
        var formato = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(ES));
        formato.setMinimumFractionDigits(minimo);
        formato.setMaximumFractionDigits(maximo);
        return formato.format(valor);
    }
}
