package io.github.lucasprezfdez.huella.catalogo;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.util.UUID;

/** Guarda la clase de IVA y no el porcentaje: si la ley cambia el tipo, el producto no hay que tocarlo. */
@Entity
class Producto {

    @Id
    private UUID id;
    private UUID empresaId;
    private String nombre;
    private BigDecimal precio;
    @Enumerated(EnumType.STRING)
    private TipoIva.Clase claseIva;

    protected Producto() {
    }

    Producto(UUID empresaId) {
        this.id = UUID.randomUUID();
        this.empresaId = empresaId;
    }

    void cambiar(String nombre, BigDecimal precio, TipoIva.Clase claseIva) {
        this.nombre = nombre;
        this.precio = precio;
        this.claseIva = claseIva;
    }

    UUID getId() {
        return id;
    }

    String getNombre() {
        return nombre;
    }

    BigDecimal getPrecio() {
        return precio;
    }

    TipoIva.Clase getClaseIva() {
        return claseIva;
    }
}
