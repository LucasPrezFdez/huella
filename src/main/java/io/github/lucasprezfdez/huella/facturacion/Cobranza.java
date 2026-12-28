package io.github.lucasprezfdez.huella.facturacion;

import io.github.lucasprezfdez.huella.auditoria.Auditoria;
import io.github.lucasprezfdez.huella.comun.Importe;
import io.github.lucasprezfdez.huella.comun.web.DatoNoValido;
import io.github.lucasprezfdez.huella.comun.web.NoEncontrado;
import io.github.lucasprezfdez.huella.comun.web.OperacionNoPermitida;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Anota lo que se cobra de cada factura (ADR-015). No toca la factura ni la cadena de registros. */
@Service
public class Cobranza {

    private final Facturas facturas;
    private final Cobros cobros;
    private final Saldos saldos;
    private final Auditoria auditoria;
    private final Clock reloj;

    Cobranza(Facturas facturas, Cobros cobros, Saldos saldos, Auditoria auditoria, Clock reloj) {
        this.facturas = facturas;
        this.cobros = cobros;
        this.saldos = saldos;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    /** Con la factura bloqueada, dos cobros a la vez no pueden sumar más de lo que se debe. */
    @Transactional
    public void anotar(UUID empresaId, UUID facturaId, LocalDate fecha, BigDecimal importe, MedioDeCobro medio) {
        var factura = facturas.bloquear(facturaId).orElseThrow(Borradores::noExiste);
        var saldo = saldos.findById(facturaId).orElseThrow(() -> new OperacionNoPermitida("Solo se cobran las facturas emitidas que siguen en vigor"));
        if (fecha.isAfter(LocalDate.now(reloj))) {
            throw new DatoNoValido("fecha", "No puede ser posterior a hoy");
        }
        if (importe.signum() == 0) {
            throw new DatoNoValido("importe", "Escribe un importe distinto de cero");
        }
        var pendiente = saldo.getPendiente();
        if (pendiente.signum() == 0) {
            throw new OperacionNoPermitida("Esta factura ya no tiene nada pendiente");
        }
        if (importe.signum() != pendiente.signum()) {
            throw new DatoNoValido("importe", pendiente.signum() > 0 ? "Tiene que ser mayor que cero" : "Hay que devolver dinero: tiene que ser negativo");
        }
        if (importe.abs().compareTo(pendiente.abs()) > 0) {
            throw new DatoNoValido("importe", "Es más de lo que queda pendiente");
        }
        var cobro = cobros.saveAndFlush(new Cobro(empresaId, facturaId, fecha, new Importe(importe), medio, reloj.instant()));
        auditoria.anotar(importe.signum() > 0 ? "Cobro anotado" : "Devolución anotada", factura.getNumSerie() + ": " + cobro.getImporte() + " €");
    }

    @Transactional
    public void quitar(UUID facturaId, UUID cobroId) {
        var factura = facturas.bloquear(facturaId).orElseThrow(Borradores::noExiste);
        var cobro = cobros.findByIdAndFacturaId(cobroId, facturaId).orElseThrow(() -> new NoEncontrado("No existe ese cobro"));
        cobros.delete(cobro);
        auditoria.anotar("Cobro quitado", factura.getNumSerie() + ": " + cobro.getImporte() + " €");
    }
}
