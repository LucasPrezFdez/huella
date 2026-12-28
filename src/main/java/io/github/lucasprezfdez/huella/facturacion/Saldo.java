package io.github.lucasprezfdez.huella.facturacion;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/** Lo que queda por cobrar de una factura. Es una vista: la cuenta la hace PostgreSQL y no se guarda en ningún sitio. */
@Entity
@Immutable
class Saldo {

    enum Estado {
        /** Queda todo por cobrar y no ha vencido. */
        PENDIENTE,
        /** Se ha cobrado una parte y no ha vencido. */
        PARCIAL,
        VENCIDA,
        COBRADA,
        /** La rectificativa la ha dejado a cero sin que se llegara a cobrar. */
        SALDADA,
        /** Se cobró y después se rectificó: hay que devolver dinero. */
        A_DEVOLVER
    }

    @Id
    private UUID facturaId;
    private BigDecimal pendiente;
    private BigDecimal cobrado;
    private LocalDate vencimiento;

    protected Saldo() {
    }

    Estado estado(LocalDate hoy) {
        if (pendiente.signum() < 0) {
            return Estado.A_DEVOLVER;
        }
        if (pendiente.signum() == 0) {
            return cobrado.signum() == 0 ? Estado.SALDADA : Estado.COBRADA;
        }
        if (vencimiento != null && vencimiento.isBefore(hoy)) {
            return Estado.VENCIDA;
        }
        return cobrado.signum() == 0 ? Estado.PENDIENTE : Estado.PARCIAL;
    }

    UUID getFacturaId() {
        return facturaId;
    }

    BigDecimal getPendiente() {
        return pendiente;
    }

    BigDecimal getCobrado() {
        return cobrado;
    }

    LocalDate getVencimiento() {
        return vencimiento;
    }
}
