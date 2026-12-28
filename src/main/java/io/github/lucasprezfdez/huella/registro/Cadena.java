package io.github.lucasprezfdez.huella.registro;

import io.github.lucasprezfdez.huella.comun.bd.EmpresaActiva;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** La cadena de registros de la empresa activa: su cabeza y sus filas (ADR-013). */
@Component
public class Cadena {

    /** Cuántos registros hay y el sello del último. */
    record Cabeza(int posicion, String sello) { }

    private static final RowMapper<Registro> FILA = (f, n) -> new Registro(f.getObject("id", UUID.class), f.getObject("empresa_id", UUID.class),
            f.getInt("posicion"), Registro.Tipo.valueOf(f.getString("tipo")), f.getObject("factura_id", UUID.class), f.getString("num_serie"),
            f.getObject("fecha_expedicion", LocalDate.class), f.getString("generado"), f.getString("huella"), f.getString("xml"),
            f.getString("sello"));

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
        cabezaBloqueada();
    }

    Cabeza cabezaBloqueada() {
        return jdbc.sql("""
                INSERT INTO cadena AS c (empresa_id) VALUES (?)
                ON CONFLICT (empresa_id) DO UPDATE SET empresa_id = c.empresa_id
                RETURNING posicion, sello""")
                .param(EmpresaActiva.obligatoria()).query((f, n) -> new Cabeza(f.getInt(1), f.getString(2))).single();
    }

    Cabeza cabeza() {
        return jdbc.sql("SELECT posicion, sello FROM cadena").query((f, n) -> new Cabeza(f.getInt(1), f.getString(2)))
                .optional().orElse(new Cabeza(0, Registro.SIN_SELLO));
    }

    void anadir(Registro r) {
        jdbc.sql("""
                INSERT INTO registro (id, empresa_id, posicion, tipo, factura_id, num_serie, fecha_expedicion, generado, huella, xml, sello)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""")
                .params(r.id(), r.empresaId(), r.posicion(), r.tipo().name(), r.facturaId(), r.numSerie(), r.fechaExpedicion(), r.generado(),
                        r.huella(), r.xml(), r.sello()).update();
        jdbc.sql("UPDATE cadena SET posicion = ?, sello = ?").params(r.posicion(), r.sello()).update();
    }

    /** Hasta {@code cuantos} registros a partir de una posición, en orden. */
    List<Registro> desde(int posicion, int cuantos) {
        return jdbc.sql("SELECT * FROM registro WHERE posicion >= ? ORDER BY posicion LIMIT ?").params(posicion, cuantos).query(FILA).list();
    }

    Optional<Registro> porId(UUID id) {
        return jdbc.sql("SELECT * FROM registro WHERE id = ?").param(id).query(FILA).optional();
    }

    List<Registro> deFactura(UUID factura) {
        return jdbc.sql("SELECT * FROM registro WHERE factura_id = ? ORDER BY posicion").param(factura).query(FILA).list();
    }

    List<Registro> ultimos(int saltar, int cuantos) {
        return jdbc.sql("SELECT * FROM registro ORDER BY posicion DESC LIMIT ? OFFSET ?").params(cuantos, saltar).query(FILA).list();
    }

    long contar() {
        return jdbc.sql("SELECT count(*) FROM registro").query(Long.class).single();
    }
}
