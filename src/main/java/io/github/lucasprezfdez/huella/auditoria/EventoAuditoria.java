package io.github.lucasprezfdez.huella.auditoria;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;

@Entity
class EventoAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private UUID empresaId;
    private Instant cuando;
    private String usuario;
    private String accion;
    private String detalle;

    protected EventoAuditoria() {
    }

    EventoAuditoria(UUID empresaId, Instant cuando, String usuario, String accion, String detalle) {
        this.empresaId = empresaId;
        this.cuando = cuando;
        this.usuario = usuario;
        this.accion = accion;
        this.detalle = detalle;
    }

    Long getId() {
        return id;
    }

    Instant getCuando() {
        return cuando;
    }

    String getUsuario() {
        return usuario;
    }

    String getAccion() {
        return accion;
    }

    String getDetalle() {
        return detalle;
    }
}
