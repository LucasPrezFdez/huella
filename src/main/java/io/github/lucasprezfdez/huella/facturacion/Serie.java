package io.github.lucasprezfdez.huella.facturacion;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/** Una serie no cambia después de crearla: su código forma parte de los números ya emitidos. */
@Entity
@Immutable
public class Serie {

    public enum Tipo {
        ORDINARIA, SIMPLIFICADA, RECTIFICATIVA, RECTIFICATIVA_SIMPLIFICADA, PRUEBAS
    }

    @Id
    private UUID id;
    private UUID empresaId;
    private String codigo;
    @Enumerated(EnumType.STRING)
    private Tipo tipo;

    protected Serie() {
    }

    public Serie(UUID empresaId, String codigo, Tipo tipo) {
        this.id = UUID.randomUUID();
        this.empresaId = empresaId;
        this.codigo = codigo;
        this.tipo = tipo;
    }

    public UUID getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public Tipo getTipo() {
        return tipo;
    }
}
