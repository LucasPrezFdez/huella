package io.github.lucasprezfdez.huella.empresas;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface Usuarios extends JpaRepository<Usuario, UUID> {

    Optional<Usuario> findByCorreo(String correo);

    /** {@code claveCifrada} sale siempre del {@code PasswordEncoder}. */
    @Modifying
    @Query("UPDATE Usuario u SET u.clave = :claveCifrada WHERE u.id = :id")
    void cambiarClave(UUID id, String claveCifrada);
}
