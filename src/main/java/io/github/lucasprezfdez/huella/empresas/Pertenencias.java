package io.github.lucasprezfdez.huella.empresas;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Tabla global, sin RLS: toda consulta filtra por usuario, por empresa o por los dos (ADR-004). */
public interface Pertenencias extends JpaRepository<Pertenencia, Pertenencia.Id> {

    @Query("SELECT p.rol FROM Pertenencia p WHERE p.id.usuarioId = :usuario AND p.id.empresaId = :empresa")
    Optional<Rol> rolDe(UUID usuario, UUID empresa);

    @Query("SELECT p FROM Pertenencia p JOIN FETCH p.empresa e WHERE p.id.usuarioId = :usuario ORDER BY e.razonSocial")
    List<Pertenencia> deUsuario(UUID usuario);

    @Query("SELECT p FROM Pertenencia p JOIN FETCH p.usuario u WHERE p.id.empresaId = :empresa ORDER BY u.nombre")
    List<Pertenencia> deEmpresa(UUID empresa);

    @Query("SELECT count(p) FROM Pertenencia p WHERE p.id.empresaId = :empresa AND p.rol = :rol")
    long contar(UUID empresa, Rol rol);
}
