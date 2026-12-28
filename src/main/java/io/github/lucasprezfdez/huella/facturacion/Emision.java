package io.github.lucasprezfdez.huella.facturacion;

import io.github.lucasprezfdez.huella.auditoria.Auditoria;
import io.github.lucasprezfdez.huella.catalogo.Catalogo;
import io.github.lucasprezfdez.huella.comun.Importe;
import io.github.lucasprezfdez.huella.comun.web.DatoNoValido;
import io.github.lucasprezfdez.huella.comun.web.OperacionNoPermitida;
import io.github.lucasprezfdez.huella.empresas.Empresa;
import io.github.lucasprezfdez.huella.empresas.Empresas;
import io.github.lucasprezfdez.huella.facturacion.emision.ContadorDeSerie;
import io.github.lucasprezfdez.huella.registro.Cadena;
import io.github.lucasprezfdez.huella.registro.DatosAlta;
import io.github.lucasprezfdez.huella.registro.DatosAnulacion;
import io.github.lucasprezfdez.huella.registro.Registros;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Emite y anula. El número, la factura y su registro se confirman o se deshacen juntos (ADR-005). */
@Service
public class Emision {

    private static final Logger LOG = LoggerFactory.getLogger(Emision.class);
    private static final Importe LIMITE_SIMPLIFICADA = Importe.de("400.00");
    private static final Importe LIMITE_SIMPLIFICADA_MINORISTA = Importe.de("3000.00");

    private final Facturas facturas;
    private final Empresas empresas;
    private final Catalogo catalogo;
    private final Cadena cadena;
    private final ContadorDeSerie contador;
    private final Registros registros;
    private final Auditoria auditoria;
    private final Clock reloj;
    private final TransactionTemplate transaccion;

    Emision(Facturas facturas, Empresas empresas, Catalogo catalogo, Cadena cadena, ContadorDeSerie contador,
            Registros registros, Auditoria auditoria, Clock reloj, TransactionTemplate transaccion) {
        this.facturas = facturas;
        this.empresas = empresas;
        this.catalogo = catalogo;
        this.cadena = cadena;
        this.contador = contador;
        this.registros = registros;
        this.auditoria = auditoria;
        this.reloj = reloj;
        this.transaccion = transaccion;
    }

    /** Se repite una vez si PostgreSQL corta la transacción por un interbloqueo. El primer intento se deshizo entero. */
    public Factura emitir(UUID empresaId, UUID id, int version) {
        return enTransaccion(() -> intentar(empresaId, id, version));
    }

    /** Deja sin efecto una factura emitida por error. Conserva su número, y la anulación es otro registro de la cadena. */
    public Factura anular(UUID id) {
        return enTransaccion(() -> {
            cadena.bloquear();
            var factura = facturas.bloquear(id).orElseThrow(Borradores::noExiste);
            if (facturas.rectificativaDe(id).isPresent()) {
                throw new OperacionNoPermitida("Esta factura tiene una rectificativa. Descártala o anúlala antes.");
            }
            factura.anular();
            facturas.flush();
            registros.anulacion(new DatosAnulacion(id, factura.getEmisorNif(), factura.getNumSerie(), factura.getFechaExpedicion()));
            auditoria.anotar("Factura anulada", factura.getNumSerie());
            return factura;
        });
    }

    private Factura enTransaccion(Supplier<Factura> trabajo) {
        try {
            return transaccion.execute(t -> trabajo.get());
        } catch (PessimisticLockingFailureException e) {
            LOG.warn("Se repite la operación por un conflicto de bloqueos");
            return transaccion.execute(t -> trabajo.get());
        }
    }

    /** Orden de los bloqueos: cabeza de la cadena, borrador y contador. Quien cambia un borrador solo bloquea el borrador. */
    private Factura intentar(UUID empresaId, UUID id, int version) {
        cadena.bloquear();
        var factura = facturas.bloquear(id).orElseThrow(Borradores::noExiste);
        factura.exigirBorrador();
        factura.exigirVersion(version);
        var empresa = empresas.findById(empresaId).orElseThrow();
        if (factura.getTipo().llevaCliente()) {
            ponerClienteDeHoy(factura);
        }
        comprobar(factura, empresa);

        var hoy = LocalDate.now(reloj);
        var numero = contador.siguiente(empresaId, factura.getSerie().getId(), hoy);
        if (numero.isEmpty()) {
            // Dos emisiones se han cruzado a medianoche: con la fila ya bloqueada, se vuelve a mirar la fecha.
            hoy = LocalDate.now(reloj);
            numero = contador.siguiente(empresaId, factura.getSerie().getId(), hoy);
        }
        if (numero.isEmpty()) {
            throw new OperacionNoPermitida("La fecha del sistema es anterior a la última factura de la serie. No se ha emitido nada.");
        }
        factura.emitir(empresa, hoy, numero.getAsInt());
        facturas.flush();
        registros.alta(datosDelAlta(factura));
        auditoria.anotar("Factura emitida", factura.getNumSerie());
        return factura;
    }

    private DatosAlta datosDelAlta(Factura f) {
        var original = f.getRectificadaId() == null ? null : facturas.findById(f.getRectificadaId()).orElseThrow();
        return new DatosAlta(f.getId(), f.getEmisorNif(), f.getEmisorNombre(), f.getNumSerie(), f.getFechaExpedicion(), f.getTipo().name(),
                original == null ? null : new DatosAlta.Rectificada(original.getNumSerie(), original.getFechaExpedicion()),
                f.getFechaOperacion(), f.getLineas().stream().map(Linea::descripcion).distinct().collect(Collectors.joining("; ")),
                f.getClienteNif() == null ? null : new DatosAlta.Destinatario(f.getClienteNombre(), f.getClienteNif()),
                f.totales().desgloses().stream().map(d -> new DatosAlta.Detalle(d.tipoIva(), d.base(), d.cuota())).toList(),
                f.getCuota(), f.getTotal());
    }

    private void ponerClienteDeHoy(Factura factura) {
        if (factura.getClienteId() == null) {
            throw new DatoNoValido("clienteId", "Elige el cliente antes de emitir");
        }
        factura.ponerCliente(factura.getClienteId(), catalogo.cliente(factura.getClienteId()).orElseThrow());
    }

    private void comprobar(Factura factura, Empresa empresa) {
        if (factura.getLineas().isEmpty()) {
            throw new DatoNoValido("lineas", "Añade al menos una línea antes de emitir");
        }
        if (factura.getTipo() == TipoFactura.F2) {
            var limite = empresa.isActividadMinorista() ? LIMITE_SIMPLIFICADA_MINORISTA : LIMITE_SIMPLIFICADA;
            if (factura.getTotal().compareTo(limite) > 0) {
                throw new DatoNoValido("lineas", "Una factura simplificada no puede pasar de " + limite.valor().toBigInteger()
                        + " € con IVA. Haz una factura completa.");
            }
        }
        if (factura.getRectificadaId() != null
                && facturas.findById(factura.getRectificadaId()).orElseThrow().getEstado() != Factura.Estado.EMITIDA) {
            throw new OperacionNoPermitida("La factura que corrige está anulada");
        }
    }
}
