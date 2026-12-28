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
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Convierte un borrador en factura: número, fecha y factura se confirman o se deshacen juntos (ADR-005). */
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
    private final Auditoria auditoria;
    private final Clock reloj;
    private final TransactionTemplate transaccion;

    Emision(Facturas facturas, Empresas empresas, Catalogo catalogo, Cadena cadena, ContadorDeSerie contador,
            Auditoria auditoria, Clock reloj, TransactionTemplate transaccion) {
        this.facturas = facturas;
        this.empresas = empresas;
        this.catalogo = catalogo;
        this.cadena = cadena;
        this.contador = contador;
        this.auditoria = auditoria;
        this.reloj = reloj;
        this.transaccion = transaccion;
    }

    /** Se repite una vez si PostgreSQL corta la transacción por un interbloqueo. El primer intento se deshizo entero. */
    public Factura emitir(UUID empresaId, UUID id, int version) {
        try {
            return transaccion.execute(t -> intentar(empresaId, id, version));
        } catch (PessimisticLockingFailureException e) {
            LOG.warn("Se repite la emisión por un conflicto de bloqueos");
            return transaccion.execute(t -> intentar(empresaId, id, version));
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
        auditoria.anotar("Factura emitida", factura.getNumSerie());
        return factura;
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
