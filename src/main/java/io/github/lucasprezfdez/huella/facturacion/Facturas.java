package io.github.lucasprezfdez.huella.facturacion;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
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
            SELECT f FROM Factura f LEFT JOIN Saldo s ON s.facturaId = f.id
             WHERE ((:estado IS NULL AND f.estado <> DESCARTADA) OR f.estado = :estado)
               AND (lower(coalesce(f.numSerie, '')) LIKE lower(concat('%', :texto, '%'))
                 OR lower(coalesce(f.clienteNombre, '')) LIKE lower(concat('%', :texto, '%')))
               AND (:cobro = ''
                 OR (:cobro = 'PENDIENTE' AND s.pendiente <> 0)
                 OR (:cobro = 'VENCIDA' AND s.pendiente > 0 AND s.vencimiento < :hoy)
                 OR (:cobro = 'COBRADA' AND s.pendiente = 0 AND s.cobrado <> 0))
             ORDER BY f.creada DESC, f.id""")
    Page<Factura> buscar(Factura.Estado estado, String texto, String cobro, LocalDate hoy, Pageable pagina);

    long countByEstado(Factura.Estado estado);

    @Query("""
            SELECT DISTINCT f FROM Factura f JOIN FETCH f.lineas
             WHERE f.estado IN (EMITIDA, ANULADA) AND f.fechaExpedicion BETWEEN :desde AND :hasta
             ORDER BY f.fechaExpedicion, f.numSerie""")
    List<Factura> expedidasEntre(LocalDate desde, LocalDate hasta);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Factura f WHERE f.id = :id")
    Optional<Factura> bloquear(UUID id);

    @Query("""
            SELECT f FROM Factura f WHERE f.rectificadaId = :id AND f.estado IN (BORRADOR, EMITIDA)""")
    Optional<Factura> rectificativaDe(UUID id);
}
