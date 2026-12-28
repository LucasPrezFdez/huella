package io.github.lucasprezfdez.huella;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Vigila el esquema entero, también las tablas que se añadan después (ADR-004). */
@TestDeAplicacion
class EsquemaTest {

    @Autowired JdbcClient jdbc;

    @Test
    void lasTablasDeEmpresaTienenLaRlsForzadaYUnaPolitica() {
        var sinProteger = jdbc.sql("""
                SELECT c.relname FROM pg_class c JOIN pg_attribute a ON a.attrelid = c.oid AND a.attname = 'empresa_id'
                 WHERE c.relnamespace = 'huella'::regnamespace AND c.relkind IN ('r', 'p') AND c.relname <> 'pertenencia'
                   AND NOT (c.relrowsecurity AND c.relforcerowsecurity AND EXISTS (SELECT 1 FROM pg_policy p WHERE p.polrelid = c.oid))
                """).query(String.class).list();
        assertThat(sinProteger).isEmpty();
    }

    @Test
    void lasUnicasTablasSinEmpresaSonLasGlobales() {
        var globales = jdbc.sql("""
                SELECT c.relname FROM pg_class c
                 WHERE c.relnamespace = 'huella'::regnamespace AND c.relkind IN ('r', 'p') AND NOT c.relrowsecurity
                """).query(String.class).list();
        assertThat(globales).isSubsetOf("empresa", "usuario", "pertenencia", "tipo_iva", "flyway_schema_history");
    }

    @Test
    void lasClavesAjenasEntreTablasDeEmpresaIncluyenLaEmpresa() {
        var sinEmpresa = jdbc.sql("""
                SELECT k.conname FROM pg_constraint k
                  JOIN pg_attribute o ON o.attrelid = k.conrelid AND o.attname = 'empresa_id'
                  JOIN pg_attribute d ON d.attrelid = k.confrelid AND d.attname = 'empresa_id'
                 WHERE k.contype = 'f' AND k.connamespace = 'huella'::regnamespace AND NOT (o.attnum = ANY (k.conkey))
                """).query(String.class).list();
        assertThat(sinEmpresa).isEmpty();
    }
}
