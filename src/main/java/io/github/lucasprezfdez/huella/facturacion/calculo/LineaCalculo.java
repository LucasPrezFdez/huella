package io.github.lucasprezfdez.huella.facturacion.calculo;

import io.github.lucasprezfdez.huella.comun.Importe;
import java.math.BigDecimal;

/** Lo que hace falta de una línea para calcular: precio sin IVA, y descuento e IVA en tanto por ciento. */
public record LineaCalculo(BigDecimal cantidad, BigDecimal precio, BigDecimal descuento, BigDecimal tipoIva) {

    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    /** Primer punto de redondeo del ADR-006. */
    public Importe importe() {
        return Importe.redondear(cantidad.multiply(precio).multiply(CIEN.subtract(descuento)).movePointLeft(2));
    }
}
