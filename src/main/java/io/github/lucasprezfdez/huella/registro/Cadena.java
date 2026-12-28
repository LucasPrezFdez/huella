package io.github.lucasprezfdez.huella.registro;

import io.github.lucasprezfdez.huella.comun.bd.EmpresaActiva;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** La cabeza de la cadena de registros de una empresa. */
@Component
public class Cadena {

    private final JdbcClient jdbc;

    Cadena(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Bloquea la cabeza hasta el final de la transacción, y la crea la primera vez. Es siempre el primer bloqueo de una
     * emisión o de una anulación (ADR-005): por eso en cada empresa van de una en una.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void bloquear() {
        jdbc.sql("""
                INSERT INTO cadena AS c (empresa_id) VALUES (?)
                ON CONFLICT (empresa_id) DO UPDATE SET empresa_id = c.empresa_id""")
                .param(EmpresaActiva.obligatoria()).update();
    }
}
