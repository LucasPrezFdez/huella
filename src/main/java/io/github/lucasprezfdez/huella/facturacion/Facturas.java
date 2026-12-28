package io.github.lucasprezfdez.huella.facturacion;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface Facturas extends JpaRepository<Factura, UUID> {

    /** Las descartadas solo salen si se piden: ya no sirven para trabajar. */
    @Query("""
            SELECT f FROM Factura f
             WHERE ((:estado IS NULL AND f.estado <> DESCARTADA) OR f.estado = :estado)
               AND (lower(coalesce(f.numSerie, '')) LIKE lower(concat('%', :texto, '%'))
                 OR lower(coalesce(f.clienteNombre, '')) LIKE lower(concat('%', :texto, '%')))
             ORDER BY f.creada DESC, f.id""")
    Page<Factura> buscar(Factura.Estado estado, String texto, Pageable pagina);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Factura f WHERE f.id = :id")
    Optional<Factura> bloquear(UUID id);

    @Query("""
            SELECT f FROM Factura f WHERE f.rectificadaId = :id AND f.estado IN (BORRADOR, EMITIDA)""")
    Optional<Factura> rectificativaDe(UUID id);
}
