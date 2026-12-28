package io.github.lucasprezfdez.huella.empresas.sesion;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** Quién ha entrado. No lleva roles: se leen de la base de datos en cada petición (ADR-014). */
public final class UsuarioEnSesion implements UserDetails, CredentialsContainer {

    private static final long serialVersionUID = 1L;

    private final UUID id;
    private final String correo;
    private final String nombre;
    private String clave;

    public UsuarioEnSesion(UUID id, String correo, String nombre, String clave) {
        this.id = id;
        this.correo = correo;
        this.nombre = nombre;
        this.clave = clave;
    }

    public UUID id() {
        return id;
    }

    public String nombre() {
        return nombre;
    }

    @Override
    public String getUsername() {
        return correo;
    }

    @Override
    public String getPassword() {
        return clave;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of();
    }

    @Override
    public void eraseCredentials() {
        clave = null;
    }
}
