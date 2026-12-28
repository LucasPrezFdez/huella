package io.github.lucasprezfdez.huella.registro;

import io.github.lucasprezfdez.huella.auditoria.Auditoria;
import io.github.lucasprezfdez.huella.comun.bd.EmpresaActiva;
import io.github.lucasprezfdez.huella.comun.web.OperacionNoPermitida;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Añade registros a la cadena de la empresa activa, dentro de la transacción que emite o anula. */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class Registros {

    private static final Logger LOG = LoggerFactory.getLogger(Registros.class);
    private static final Duration MARGEN = Duration.ofMinutes(1);

    private final Cadena cadena;
    private final SistemaInformatico sistema;
    private final EsquemaAeat esquema;
    private final Auditoria auditoria;
    private final Clock reloj;

    Registros(Cadena cadena, SistemaInformatico sistema, EsquemaAeat esquema, Auditoria auditoria, Clock reloj) {
        this.cadena = cadena;
        this.sistema = sistema;
        this.esquema = esquema;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    public void alta(DatosAlta d) {
        var anterior = ultimoComprobado();
        String generado = ahora(anterior);
        String huella = Huella.deAlta(d.emisor().valor(), d.numSerie(), XmlDeRegistro.FECHA.format(d.fechaExpedicion()), d.tipo(),
                d.cuotaTotal().toString(), d.importeTotal().toString(), anterior == null ? "" : anterior.huella(), generado);
        String xml = XmlDeRegistro.alta(d, anterior, sistema.para(EmpresaActiva.obligatoria()), generado, huella);
        guardar(Registro.Tipo.ALTA, d.facturaId(), d.numSerie(), d.fechaExpedicion(), anterior, generado, huella, xml);
    }

    public void anulacion(DatosAnulacion d) {
        var anterior = ultimoComprobado();
        String generado = ahora(anterior);
        String huella = Huella.deAnulacion(d.emisor().valor(), d.numSerie(), XmlDeRegistro.FECHA.format(d.fechaExpedicion()),
                anterior == null ? "" : anterior.huella(), generado);
        String xml = XmlDeRegistro.anulacion(d, anterior, sistema.para(EmpresaActiva.obligatoria()), generado, huella);
        guardar(Registro.Tipo.ANULACION, d.facturaId(), d.numSerie(), d.fechaExpedicion(), anterior, generado, huella, xml);
    }

    private void guardar(Registro.Tipo tipo, UUID factura, String numSerie, LocalDate fecha, Registro anterior, String generado, String huella,
            String xml) {
        esquema.validar(xml); // un registro inalterable no se puede arreglar después (ADR-007)
        var id = UUID.randomUUID();
        var empresa = EmpresaActiva.obligatoria();
        int posicion = anterior == null ? 1 : anterior.posicion() + 1;
        String selloAnterior = anterior == null ? Registro.SIN_SELLO : anterior.sello();
        String sello = Registro.sello(selloAnterior, id, empresa, posicion, tipo, factura, numSerie, fecha, generado, huella, xml);
        cadena.anadir(new Registro(id, empresa, posicion, tipo, factura, numSerie, fecha, generado, huella, xml, sello));
    }

    /** El último registro, recalculado antes de encadenar otro (art. 7.i de la orden). {@code null} si no hay ninguno. */
    private Registro ultimoComprobado() {
        var cabeza = cadena.cabezaBloqueada();
        if (cabeza.posicion() == 0) {
            return null;
        }
        var dos = cadena.desde(cabeza.posicion() - 1, 3);
        var ultimo = dos.isEmpty() ? null : dos.getLast();
        var penultimo = dos.size() == 2 ? dos.getFirst() : null;
        if (ultimo == null || ultimo.posicion() != cabeza.posicion() || !ultimo.sello().equals(cabeza.sello())
                || !Comprobacion.problemas(ultimo, penultimo).isEmpty()) {
            LOG.error("El último registro de la cadena no cuadra");
            throw new OperacionNoPermitida("El último registro de la cadena no cuadra, así que no se ha emitido nada. Comprueba la cadena en «Registros».");
        }
        return ultimo;
    }

    private String ahora(Registro anterior) {
        var ahora = OffsetDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS);
        if (anterior != null && ahora.plus(MARGEN).isBefore(OffsetDateTime.parse(anterior.generado()))) {
            auditoria.anotar("Reloj atrasado", "El registro anterior es de " + anterior.generado());
        }
        return DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(ahora);
    }
}
