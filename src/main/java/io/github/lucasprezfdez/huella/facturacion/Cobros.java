package io.github.lucasprezfdez.huella.facturacion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface Cobros extends JpaRepository<Cobro, UUID> {

    List<Cobro> findByFacturaIdOrderByFechaAscAnotadoAsc(UUID facturaId);

    Optional<Cobro> findByIdAndFacturaId(UUID id, UUID facturaId);

    /** Lo que ha entrado desde un día, con las devoluciones restando. */
    @Query(value = "SELECT coalesce(sum(importe), 0) FROM cobro WHERE fecha >= :desde", nativeQuery = true)
    BigDecimal cobradoDesde(LocalDate desde);

    boolean existsByFacturaId(UUID facturaId);
}
