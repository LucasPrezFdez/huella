package io.github.lucasprezfdez.huella.facturacion;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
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

    /** Lo que comparten el listado y sus sumas. Las descartadas solo salen si se piden: ya no sirven para trabajar. */
    String FILTRO = """
             FROM Factura f LEFT JOIN Saldo s ON s.facturaId = f.id
             WHERE ((:estado IS NULL AND f.estado <> DESCARTADA) OR f.estado = :estado)
               AND (lower(coalesce(f.numSerie, '')) LIKE lower(concat('%', :texto, '%'))
                 OR lower(coalesce(f.clienteNombre, '')) LIKE lower(concat('%', :texto, '%')))
               AND (:cobro = ''
                 OR (:cobro = 'PENDIENTE' AND s.pendiente <> 0)
                 OR (:cobro = 'VENCIDA' AND s.pendiente > 0 AND s.vencimiento < :hoy)
                 OR (:cobro = 'COBRADA' AND s.pendiente = 0 AND s.cobrado <> 0))
               AND (:clienteId IS NULL OR f.clienteId = :clienteId)
               AND (cast(:desde AS LocalDate) IS NULL OR f.fechaExpedicion >= :desde)
               AND (cast(:hasta AS LocalDate) IS NULL OR f.fechaExpedicion <= :hasta)
            """;

    @Query("SELECT f" + FILTRO)
    Page<Factura> buscar(Factura.Estado estado, String texto, String cobro, UUID clienteId, LocalDate desde, LocalDate hasta, LocalDate hoy, Pageable pagina);

    /** El total cuenta solo lo emitido: un borrador puede cambiar y una anulada ya no vale. */
    record Sumas(long facturas, BigDecimal total, BigDecimal pendiente, BigDecimal vencido) { }

    @Query("""
            SELECT count(f), coalesce(sum(CASE WHEN f.estado = EMITIDA THEN cast(f.total AS BigDecimal) END), 0), coalesce(sum(s.pendiente), 0),
                   coalesce(sum(CASE WHEN s.pendiente > 0 AND s.vencimiento < :hoy THEN s.pendiente END), 0)
            """ + FILTRO)
    Sumas sumar(Factura.Estado estado, String texto, String cobro, UUID clienteId, LocalDate desde, LocalDate hasta, LocalDate hoy);

    /** Lo que debe cada cliente, o lo que hay que devolverle si es negativo. Quien está al día no sale. */
    record DeCliente(UUID clienteId, BigDecimal pendiente, BigDecimal vencido) { }

    @Query("""
            SELECT f.clienteId, sum(s.pendiente), coalesce(sum(CASE WHEN s.pendiente > 0 AND s.vencimiento < :hoy THEN s.pendiente END), 0)
              FROM Factura f JOIN Saldo s ON s.facturaId = f.id
             WHERE f.clienteId IS NOT NULL
             GROUP BY f.clienteId
            HAVING sum(s.pendiente) <> 0""")
    List<DeCliente> saldosPorCliente(LocalDate hoy);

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
