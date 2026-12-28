package io.github.lucasprezfdez.huella.comun.bd;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.lucasprezfdez.huella.BaseCompartida;
import io.github.lucasprezfdez.huella.Datos;
import io.github.lucasprezfdez.huella.PostgresDePrueba;
import io.github.lucasprezfdez.huella.TestDeAplicacion;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

/** Con una sola conexión en el pool, cualquier resto de la transacción anterior se vería en la siguiente. */
@TestDeAplicacion
@TestPropertySource(properties = "spring.datasource.hikari.maximum-pool-size=1")
class EmpresaActivaTest {

    @Autowired Datos datos;
    @Autowired JdbcClient jdbc;
    @Autowired TransactionTemplate tx;

    private UUID a;
    private UUID b;

    @BeforeEach
    void unEventoEnCadaEmpresa() {
        a = datos.empresa().getId();
        b = datos.empresa().getId();
        EmpresaActiva.en(a, () -> anotar(a));
        EmpresaActiva.en(b, () -> anotar(b));
    }

    @Test
    void cadaTransaccionSoloVeSuEmpresa() {
        for (int i = 0; i < 5; i++) {
            assertThat(EmpresaActiva.en(a, this::empresasVisibles)).isEqualTo(a.toString());
            assertThat(EmpresaActiva.en(b, this::empresasVisibles)).isEqualTo(b.toString());
        }
    }

    @Test
    void sinEmpresaNoSeVeNadaYNoSePuedeEscribir() {
        EmpresaActiva.en(a, this::empresasVisibles); // la conexión ya se ha usado con una empresa
        assertThat(empresasVisibles()).isNull();
        assertThatThrownBy(() -> anotar(a)).hasStackTraceContaining("row-level security");
    }

    @Test
    void noSePuedeEscribirEnOtraEmpresa() {
        assertThatThrownBy(() -> EmpresaActiva.en(a, () -> anotar(b))).hasStackTraceContaining("row-level security");
    }

    @Test
    void otroHiloNoHeredaLaEmpresaYPuedeFijarLaSuya() {
        EmpresaActiva.en(a, () -> {
            assertThat(CompletableFuture.supplyAsync(EmpresaActiva::actual).join()).isEmpty();
            assertThat(CompletableFuture.supplyAsync(() -> EmpresaActiva.en(b, this::empresasVisibles)).join()).isEqualTo(b.toString());
            return null;
        });
    }

    @Test
    void laAplicacionNoArrancaConElRolDelDuenoNiConElSuperusuario() {
        var url = BaseCompartida.POSTGRES.getJdbcUrl();
        var dueno = new DriverManagerDataSource(url, "huella_owner", PostgresDePrueba.CLAVE);
        var superusuario = new DriverManagerDataSource(url, BaseCompartida.POSTGRES.getUsername(), BaseCompartida.POSTGRES.getPassword());
        assertThatThrownBy(() -> new ComprobacionDelRol(dueno)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new ComprobacionDelRol(superusuario)).isInstanceOf(IllegalStateException.class);
    }

    private String empresasVisibles() {
        return tx.execute(t -> jdbc.sql("SELECT string_agg(DISTINCT empresa_id::text, ',') FROM evento_auditoria")
                .query((fila, n) -> fila.getString(1)).list().getFirst());
    }

    private Integer anotar(UUID empresa) {
        return tx.execute(t -> jdbc.sql("""
                INSERT INTO evento_auditoria (empresa_id, cuando, usuario, accion, detalle)
                VALUES (?, now(), 'test', 'Prueba', '')""").param(empresa).update());
    }
}
