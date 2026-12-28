package io.github.lucasprezfdez.huella.empresas;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.Locale;
import java.util.UUID;

@Entity
public class Usuario {

    @Id
    private UUID id;
    private String correo;
    private String nombre;
    private String clave;

    protected Usuario() {
    }

    /** {@code claveCifrada} sale siempre del {@code PasswordEncoder}. */
    public Usuario(String correo, String nombre, String claveCifrada) {
        this.id = UUID.randomUUID();
        this.correo = normalizar(correo);
        this.nombre = nombre;
        this.clave = claveCifrada;
    }

    public static String normalizar(String correo) {
        return correo.strip().toLowerCase(Locale.ROOT);
    }

    public UUID getId() {
        return id;
    }

    public String getCorreo() {
        return correo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getClave() {
        return clave;
    }
}
