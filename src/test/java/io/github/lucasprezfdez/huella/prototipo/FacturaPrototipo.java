package io.github.lucasprezfdez.huella.prototipo;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "factura")
class FacturaPrototipo {

    @Id
    private UUID id;
    private UUID empresaId;
    private UUID serieId;
    private int anio;
    private int numero;

    protected FacturaPrototipo() {
    }

    FacturaPrototipo(UUID empresaId, UUID serieId, int anio, int numero) {
        this.id = UUID.randomUUID();
        this.empresaId = empresaId;
        this.serieId = serieId;
        this.anio = anio;
        this.numero = numero;
    }
}
