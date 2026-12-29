package io.github.lucasprezfdez.huella.facturacion;

import io.github.lucasprezfdez.huella.comun.Importe;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/** Dinero recibido por una factura o, en negativo, devuelto. No se cambia: si está mal, se quita y se anota otro. */
@Entity
@Immutable
class Cobro {

    @Id
    private UUID id;
    private UUID empresaId;
    private UUID facturaId;
    private LocalDate fecha;
    private Importe importe;
    @Enumerated(EnumType.STRING)
    private MedioDeCobro medio;
    private Instant anotado;

    protected Cobro() {
    }

    Cobro(UUID empresaId, UUID facturaId, LocalDate fecha, Importe importe, MedioDeCobro medio, Instant anotado) {
        this.id = UUID.randomUUID();
        this.empresaId = empresaId;
        this.facturaId = facturaId;
        this.fecha = fecha;
        this.importe = importe;
        this.medio = medio;
        this.anotado = anotado;
    }

    UUID getId() {
        return id;
    }

    LocalDate getFecha() {
        return fecha;
    }

    Importe getImporte() {
        return importe;
    }

    MedioDeCobro getMedio() {
        return medio;
    }
}
