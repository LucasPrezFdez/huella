package io.github.lucasprezfdez.huella.catalogo;

import io.github.lucasprezfdez.huella.comun.Nif;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;

@Entity
class Cliente {

    @Id
    private UUID id;
    private UUID empresaId;
    private Nif nif;
    private String nombre;
    private String domicilio;
    private String codigoPostal;
    private String municipio;

    protected Cliente() {
    }

    Cliente(UUID empresaId) {
        this.id = UUID.randomUUID();
        this.empresaId = empresaId;
    }

    void cambiar(Nif nif, String nombre, String domicilio, String codigoPostal, String municipio) {
        this.nif = nif;
        this.nombre = nombre;
        this.domicilio = domicilio;
        this.codigoPostal = codigoPostal;
        this.municipio = municipio;
    }

    UUID getId() {
        return id;
    }

    Nif getNif() {
        return nif;
    }

    String getNombre() {
        return nombre;
    }

    String getDomicilio() {
        return domicilio;
    }

    String getCodigoPostal() {
        return codigoPostal;
    }

    String getMunicipio() {
        return municipio;
    }
}
