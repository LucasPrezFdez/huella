package io.github.lucasprezfdez.huella.empresas;

import io.github.lucasprezfdez.huella.comun.Nif;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;

/** Quien factura. El NIF y el número de instalación se fijan al darla de alta y no cambian (ADR-012). */
@Entity
public class Empresa {

    @Id
    private UUID id;
    @Column(updatable = false)
    private Nif nif;
    private String razonSocial;
    private String domicilio;
    private String codigoPostal;
    private String municipio;
    @Column(updatable = false)
    private String numeroInstalacion;
    @Column(updatable = false)
    private boolean actividadMinorista;

    protected Empresa() {
    }

    public Empresa(Nif nif, String razonSocial, String domicilio, String codigoPostal, String municipio, boolean actividadMinorista) {
        this.id = UUID.randomUUID();
        this.nif = nif;
        this.numeroInstalacion = UUID.randomUUID().toString();
        this.actividadMinorista = actividadMinorista;
        cambiarDatos(razonSocial, domicilio, codigoPostal, municipio);
    }

    void cambiarDatos(String razonSocial, String domicilio, String codigoPostal, String municipio) {
        this.razonSocial = razonSocial;
        this.domicilio = domicilio;
        this.codigoPostal = codigoPostal;
        this.municipio = municipio;
    }

    public UUID getId() {
        return id;
    }

    public Nif getNif() {
        return nif;
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public String getDomicilio() {
        return domicilio;
    }

    public String getCodigoPostal() {
        return codigoPostal;
    }

    public String getMunicipio() {
        return municipio;
    }

    public String getNumeroInstalacion() {
        return numeroInstalacion;
    }

    public boolean isActividadMinorista() {
        return actividadMinorista;
    }
}
