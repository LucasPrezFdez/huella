package io.github.lucasprezfdez.huella.facturacion;

import io.github.lucasprezfdez.huella.comun.Importe;
import io.github.lucasprezfdez.huella.facturacion.calculo.LineaCalculo;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import java.util.UUID;

/** Copia lo que se factura: cambiar después el producto no cambia la línea. */
@Embeddable
public record Linea(UUID empresaId, String descripcion, BigDecimal cantidad, BigDecimal precio, BigDecimal descuento,
        BigDecimal tipoIva, Importe importe) {

    static Linea de(UUID empresaId, String descripcion, LineaCalculo c) {
        return new Linea(empresaId, descripcion, c.cantidad(), c.precio(), c.descuento(), c.tipoIva(), c.importe());
    }

    LineaCalculo calculo() {
        return new LineaCalculo(cantidad, precio, descuento, tipoIva);
    }
}
