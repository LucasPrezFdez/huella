package io.github.lucasprezfdez.huella.facturacion;

import io.github.lucasprezfdez.huella.comun.Importe;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * El libro de facturas emitidas entre dos fechas: una fila por factura y tipo de IVA. Las anuladas salen, pero no suman.
 * Las de pruebas suman hasta que se anulan: para la AEAT son facturas como las demás (FAQ nº 10, ADR-005).
 */
record Libro(LocalDate desde, LocalDate hasta, List<Fila> filas, Importe base, Importe cuota, Importe total, Importe retencion) {

    record Fila(UUID facturaId, LocalDate fecha, LocalDate fechaOperacion, String numero, TipoFactura tipo, boolean anulada, String nif, String cliente,
            String tipoIva, Importe base, Importe cuota) { }

    static Libro de(LocalDate desde, LocalDate hasta, List<Factura> facturas) {
        var filas = facturas.stream().flatMap(f -> f.totales().desgloses().stream().map(d -> new Fila(f.getId(), f.getFechaExpedicion(),
                f.getFechaOperacion(), f.getNumSerie(), f.getTipo(), f.getEstado() == Factura.Estado.ANULADA,
                f.getClienteNif() == null ? "" : f.getClienteNif().valor(), f.getClienteNombre() == null ? "" : f.getClienteNombre(),
                d.tipoIva().toPlainString(), d.base(), d.cuota()))).toList();
        Importe base = Importe.CERO;
        Importe cuota = Importe.CERO;
        Importe total = Importe.CERO;
        Importe retencion = Importe.CERO;
        for (var f : facturas) {
            if (f.getEstado() == Factura.Estado.EMITIDA) {
                base = base.mas(f.getBase());
                cuota = cuota.mas(f.getCuota());
                total = total.mas(f.getTotal());
                retencion = retencion.mas(f.getImporteRetencion());
            }
        }
        return new Libro(desde, hasta, filas, base, cuota, total, retencion);
    }

    /** Con punto y coma, coma decimal y BOM: así lo abre bien Excel en español. */
    String csv() {
        var csv = new StringBuilder("\uFEFFFecha;Fecha de la operación;Número;Tipo;Estado;NIF;Cliente;Tipo de IVA;Base;Cuota\r\n");
        for (var f : filas) {
            csv.append(String.join(";", f.fecha().toString(), f.fechaOperacion() == null ? "" : f.fechaOperacion().toString(), f.numero(),
                    f.tipo().name(), f.anulada() ? "Anulada" : "Emitida", f.nif(), texto(f.cliente()), f.tipoIva().replace('.', ','),
                    f.base().toString().replace('.', ','), f.cuota().toString().replace('.', ','))).append("\r\n");
        }
        return csv.toString();
    }

    /** Un nombre que empieza por {@code =}, {@code +}, {@code -} o {@code @} sería una fórmula al abrir el fichero. */
    private static String texto(String valor) {
        String seguro = !valor.isEmpty() && "=+-@".indexOf(valor.charAt(0)) >= 0 ? "'" + valor : valor;
        return "\"" + seguro.replace("\"", "\"\"") + "\"";
    }
}
