package io.github.lucasprezfdez.huella.facturacion;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.hibernate.annotations.Immutable;

/** Lo facturado en un mes, sin IVA. Es una vista. La RLS deja ver solo una empresa, y por eso el mes basta para distinguirlas. */
@Entity
@Immutable
class FacturadoMes {

    @Id
    private LocalDate mes;
    private BigDecimal base;

    protected FacturadoMes() {
    }

    LocalDate getMes() {
        return mes;
    }

    BigDecimal getBase() {
        return base;
    }
}
