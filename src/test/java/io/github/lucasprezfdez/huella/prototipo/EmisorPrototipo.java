package io.github.lucasprezfdez.huella.prototipo;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Variante C del ADR-003: SQL explícito para los bloqueos y JPA para la factura, en la misma transacción. */
@Component
class EmisorPrototipo {

    private final JdbcClient jdbc;
    private final EntityManager em;

    EmisorPrototipo(JdbcClient jdbc, EntityManager em) {
        this.jdbc = jdbc;
        this.em = em;
    }

    @Transactional
    public int emitir(UUID empresa, UUID serie, LocalDate hoy) {
        return emitir(empresa, serie, hoy, () -> { });
    }

    /** {@code trasNumerar} se ejecuta con el número ya tomado: sirve para provocar un fallo o mirar la transacción. */
    @Transactional
    public int emitir(UUID empresa, UUID serie, LocalDate hoy, Runnable trasNumerar) {
        fijarEmpresa(empresa);
        // Orden fijo de los bloqueos (ADR-005): primero la cabeza de la cadena y después el contador.
        jdbc.sql("SELECT empresa_id FROM cabeza_cadena WHERE empresa_id = :empresa FOR UPDATE")
                .param("empresa", empresa).query(UUID.class).single();
        int numero = jdbc.sql("""
                INSERT INTO contador_serie AS c (empresa_id, serie_id, anio, ultimo, ultima_fecha)
                VALUES (:empresa, :serie, :anio, 1, :hoy)
                ON CONFLICT (empresa_id, serie_id, anio) DO UPDATE
                   SET ultimo = c.ultimo + 1, ultima_fecha = EXCLUDED.ultima_fecha
                 WHERE c.ultima_fecha <= EXCLUDED.ultima_fecha
                RETURNING ultimo
                """)
                .param("empresa", empresa).param("serie", serie).param("anio", hoy.getYear()).param("hoy", hoy)
                .query(Integer.class).single();
        trasNumerar.run();
        em.persist(new FacturaPrototipo(empresa, serie, hoy.getYear(), numero));
        return numero;
    }

    void fijarEmpresa(UUID empresa) {
        jdbc.sql("SELECT set_config('huella.empresa_id', :empresa, true)")
                .param("empresa", empresa.toString()).query(String.class).single();
    }
}
