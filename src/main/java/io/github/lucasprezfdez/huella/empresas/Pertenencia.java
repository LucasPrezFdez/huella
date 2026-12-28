package io.github.lucasprezfdez.huella.empresas;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import java.util.UUID;

/** El rol de un usuario en una empresa. */
@Entity
public class Pertenencia {

    @Embeddable
    public record Id(UUID usuarioId, UUID empresaId) { }

    @EmbeddedId
    private Id id;
    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("usuarioId")
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;
    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("empresaId")
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;
    @Enumerated(EnumType.STRING)
    private Rol rol;

    protected Pertenencia() {
    }

    public Pertenencia(Usuario usuario, Empresa empresa, Rol rol) {
        this.id = new Id(usuario.getId(), empresa.getId());
        this.usuario = usuario;
        this.empresa = empresa;
        this.rol = rol;
    }

    void cambiarRol(Rol nuevo) {
        this.rol = nuevo;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public Rol getRol() {
        return rol;
    }
}
