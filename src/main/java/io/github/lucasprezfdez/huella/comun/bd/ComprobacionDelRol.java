package io.github.lucasprezfdez.huella.comun.bd;

import javax.sql.DataSource;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** La aplicación no arranca con un rol que pueda saltarse la RLS (ADR-004). */
@Component
@DependsOnDatabaseInitialization
class ComprobacionDelRol {

    ComprobacionDelRol(DataSource datos) {
        boolean peligroso = JdbcClient.create(datos).sql("""
                SELECT r.rolsuper OR r.rolbypassrls OR EXISTS (
                         SELECT 1 FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
                          WHERE c.relowner = r.oid AND c.relkind IN ('r', 'p') AND n.nspname = 'huella')
                  FROM pg_roles r WHERE r.rolname = current_user
                """).query(Boolean.class).single();
        if (peligroso) {
            throw new IllegalStateException("La aplicación tiene que conectar con un rol que no sea superusuario, no se "
                    + "salte la RLS y no sea dueño de las tablas. Usa huella_app.");
        }
    }
}
