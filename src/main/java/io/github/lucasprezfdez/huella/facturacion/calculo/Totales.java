package io.github.lucasprezfdez.huella.facturacion.calculo;

import io.github.lucasprezfdez.huella.comun.Importe;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.List;
import java.util.TreeMap;

/** Bases, cuotas, retención y totales de una factura (ADR-006). Todos los totales son sumas exactas. */
public record Totales(List<Desglose> desgloses, Importe base, Importe cuota, Importe total, Importe retencion,
        Importe aPagar) {

    /** Base y cuota de un tipo de IVA. */
    public record Desglose(BigDecimal tipoIva, Importe base, Importe cuota) { }

    public static Totales calcular(List<LineaCalculo> lineas, BigDecimal porcentajeRetencion) {
        var bases = new TreeMap<BigDecimal, Importe>(Collections.reverseOrder());
        for (var linea : lineas) {
            bases.merge(linea.tipoIva().setScale(2, RoundingMode.UNNECESSARY), linea.importe(), Importe::mas);
        }
        var desgloses = bases.entrySet().stream()
                .map(e -> new Desglose(e.getKey(), e.getValue(), porcentaje(e.getValue(), e.getKey())))
                .toList();
        Importe base = desgloses.stream().map(Desglose::base).reduce(Importe.CERO, Importe::mas);
        Importe cuota = desgloses.stream().map(Desglose::cuota).reduce(Importe.CERO, Importe::mas);
        Importe retencion = porcentaje(base, porcentajeRetencion);
        Importe total = base.mas(cuota);
        return new Totales(desgloses, base, cuota, total, retencion, total.menos(retencion));
    }

    private static Importe porcentaje(Importe base, BigDecimal tanto) {
        return Importe.redondear(base.valor().multiply(tanto).movePointLeft(2));
    }
}
