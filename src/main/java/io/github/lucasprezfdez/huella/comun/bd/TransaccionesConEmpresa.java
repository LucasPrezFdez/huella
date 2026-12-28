package io.github.lucasprezfdez.huella.comun.bd;

import jakarta.persistence.EntityManagerFactory;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.TransactionDefinition;

/**
 * Fija la empresa activa como primera sentencia de cada transacción (ADR-004). El valor es local a la transacción:
 * desaparece al confirmar o deshacer, así que la conexión vuelve limpia al pool.
 */
@Component("transactionManager")
class TransaccionesConEmpresa extends JpaTransactionManager {

    TransaccionesConEmpresa(EntityManagerFactory emf) {
        super(emf);
    }

    @Override
    protected void doBegin(Object transaccion, TransactionDefinition definicion) {
        super.doBegin(transaccion, definicion);
        var empresa = EmpresaActiva.actual();
        if (empresa.isEmpty()) {
            return;
        }
        try {
            fijarEnPostgres(empresa.get());
        } catch (SQLException | RuntimeException e) {
            doCleanupAfterCompletion(transaccion);
            throw new CannotCreateTransactionException("No se pudo fijar la empresa activa", e);
        }
    }

    private void fijarEnPostgres(UUID empresa) throws SQLException {
        Connection conexion = DataSourceUtils.getConnection(getDataSource());
        try (var sentencia = conexion.prepareStatement("SELECT set_config('huella.empresa_id', ?, true)")) {
            sentencia.setString(1, empresa.toString());
            sentencia.execute();
        } finally {
            DataSourceUtils.releaseConnection(conexion, getDataSource());
        }
    }
}
