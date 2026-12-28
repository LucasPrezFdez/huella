package io.github.lucasprezfdez.huella.prototipo;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "contador_serie")
class ContadorPrototipo {

    @Embeddable
    record Id(UUID empresaId, UUID serieId, int anio) { }

    @EmbeddedId
    private Id id;
    private int ultimo;
    private LocalDate ultimaFecha;

    protected ContadorPrototipo() {
    }

    ContadorPrototipo(Id id) {
        this.id = id;
    }

    int siguiente(LocalDate hoy) {
        ultimaFecha = hoy;
        return ++ultimo;
    }
}
