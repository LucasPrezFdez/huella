package io.github.lucasprezfdez.huella.facturacion.emision;

import java.time.LocalDate;
import java.util.OptionalInt;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Números sin huecos: el contador se incrementa en la transacción que emite y se deshace con ella (ADR-005). */
@Component
public class ContadorDeSerie {

    private final JdbcClient jdbc;

    ContadorDeSerie(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Vacío si la fecha es anterior a la última factura de la serie, sea del año que sea. */
    @Transactional(propagation = Propagation.MANDATORY)
    public OptionalInt siguiente(UUID empresa, UUID serie, LocalDate hoy) {
        return jdbc.sql("""
                INSERT INTO contador_serie AS c (empresa_id, serie_id, anio, ultimo, ultima_fecha)
                SELECT :empresa, :serie, :anio, 1, CAST(:hoy AS date)
                 WHERE NOT EXISTS (SELECT 1 FROM contador_serie o WHERE o.empresa_id = :empresa AND o.serie_id = :serie
                                      AND o.ultima_fecha > CAST(:hoy AS date))
                ON CONFLICT (empresa_id, serie_id, anio) DO UPDATE
                   SET ultimo = c.ultimo + 1, ultima_fecha = EXCLUDED.ultima_fecha
                 WHERE c.ultima_fecha <= EXCLUDED.ultima_fecha
                RETURNING ultimo""")
                .param("empresa", empresa).param("serie", serie).param("anio", hoy.getYear()).param("hoy", hoy)
                .query(Integer.class).optional().map(OptionalInt::of).orElseGet(OptionalInt::empty);
    }
}
