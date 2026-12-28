package io.github.lucasprezfdez.huella.empresas;

import io.github.lucasprezfdez.huella.comun.Nif;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Tabla global, sin RLS: toda consulta va por el identificador de una empresa ya comprobada (ADR-004). */
public interface Empresas extends JpaRepository<Empresa, UUID> {

    boolean existsByNif(Nif nif);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Empresa e WHERE e.id = :id")
    Optional<Empresa> bloquear(UUID id);
}
