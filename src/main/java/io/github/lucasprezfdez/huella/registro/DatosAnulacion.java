package io.github.lucasprezfdez.huella.registro;

import io.github.lucasprezfdez.huella.comun.Nif;
import java.time.LocalDate;
import java.util.UUID;

/** Lo que un registro de anulación necesita saber de una factura. */
public record DatosAnulacion(UUID facturaId, Nif emisor, String numSerie, LocalDate fechaExpedicion) { }
