package io.github.lucasprezfdez.huella.registro;

import java.time.LocalDate;
import java.util.UUID;

/** Una fila de la cadena. {@code xml} es el registro; el resto son copias para buscar. */
record Registro(UUID id, UUID empresaId, int posicion, Tipo tipo, UUID facturaId, String numSerie, LocalDate fechaExpedicion,
        String generado, String huella, String xml, String sello) {

    enum Tipo {
        ALTA, ANULACION
    }

    static final String SIN_SELLO = "0".repeat(64);

    /** Cubre todas las columnas y encadena con el sello anterior, así que detecta lo que la huella oficial no mira (ADR-007). */
    static String sello(String anterior, UUID id, UUID empresaId, int posicion, Tipo tipo, UUID facturaId, String numSerie,
            LocalDate fechaExpedicion, String generado, String huella, String xml) {
        return Huella.sha256(String.join("\n", anterior, id.toString(), empresaId.toString(), Integer.toString(posicion), tipo.name(),
                facturaId.toString(), numSerie, fechaExpedicion.toString(), generado, huella, xml));
    }

    String selloCalculado(String anterior) {
        return sello(anterior, id, empresaId, posicion, tipo, facturaId, numSerie, fechaExpedicion, generado, huella, xml);
    }
}
