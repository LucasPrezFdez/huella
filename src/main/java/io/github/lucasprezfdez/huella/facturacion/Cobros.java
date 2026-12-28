package io.github.lucasprezfdez.huella.facturacion;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface Cobros extends JpaRepository<Cobro, UUID> {

    List<Cobro> findByFacturaIdOrderByFechaAscAnotadoAsc(UUID facturaId);

    Optional<Cobro> findByIdAndFacturaId(UUID id, UUID facturaId);

    boolean existsByFacturaId(UUID facturaId);
}
