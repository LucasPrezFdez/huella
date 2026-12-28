package io.github.lucasprezfdez.huella.facturacion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface Saldos extends JpaRepository<Saldo, UUID> {

    record Suma(long facturas, BigDecimal importe) { }

    @Query("SELECT count(s), coalesce(sum(s.pendiente), 0) FROM Saldo s WHERE s.pendiente > 0")
    Suma porCobrar();

    @Query("SELECT count(s), coalesce(sum(s.pendiente), 0) FROM Saldo s WHERE s.pendiente > 0 AND s.vencimiento < :hoy")
    Suma vencido(LocalDate hoy);

    /** Lo primero que hay que reclamar: por vencimiento, y al final lo que no lo tiene. */
    @Query("SELECT s FROM Saldo s WHERE s.pendiente > 0 ORDER BY s.vencimiento ASC NULLS LAST, s.pendiente DESC, s.facturaId LIMIT 5")
    List<Saldo> masUrgentes();
}
