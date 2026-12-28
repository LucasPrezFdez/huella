package io.github.lucasprezfdez.huella.registro;

import io.github.lucasprezfdez.huella.comun.Importe;
import io.github.lucasprezfdez.huella.comun.Nif;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Lo que un registro de alta necesita saber de una factura. */
public record DatosAlta(UUID facturaId, Nif emisor, String nombreEmisor, String numSerie, LocalDate fechaExpedicion, String tipo,
        Rectificada rectificada, LocalDate fechaOperacion, String descripcion, Destinatario destinatario, List<Detalle> detalles,
        Importe cuotaTotal, Importe importeTotal) {

    public record Rectificada(String numSerie, LocalDate fechaExpedicion) { }

    public record Destinatario(String nombre, Nif nif) { }

    public record Detalle(BigDecimal tipoIva, Importe base, Importe cuota) { }
}
