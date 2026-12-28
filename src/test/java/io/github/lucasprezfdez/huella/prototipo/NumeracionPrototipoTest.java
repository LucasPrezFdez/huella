package io.github.lucasprezfdez.huella.prototipo;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.lucasprezfdez.huella.PostgresDePrueba;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = "spring.flyway.locations=classpath:db/prototipo")
class NumeracionPrototipoTest extends PostgresDePrueba {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 28);
    private static final int HILOS = 50;
    private static final int FACTURAS = 1000;

    @Autowired EmisorPrototipo emisor;
    @Autowired JdbcClient jdbc;
    @Autowired TransactionTemplate tx;

    private final UUID empresa = UUID.randomUUID();
    private final UUID serie = UUID.randomUUID();

    @BeforeEach
    void crearEmpresaConSuSerie() {
        tx.executeWithoutResult(t -> {
            emisor.fijarEmpresa(empresa);
            jdbc.sql("INSERT INTO empresa VALUES (?)").param(empresa).update();
            jdbc.sql("INSERT INTO cabeza_cadena VALUES (?)").param(empresa).update();
            jdbc.sql("INSERT INTO serie VALUES (?, ?, 'F')").params(empresa, serie).update();
        });
    }

    @Test
    void conectaConUnRolQueNoSeSaltaLaRls() {
        var rol = jdbc.sql("""
                SELECT r.rolname, r.rolsuper, r.rolbypassrls,
                       (SELECT count(*) FROM pg_class c WHERE c.relowner = r.oid) AS propias
                  FROM pg_roles r WHERE r.rolname = current_user
                """).query().singleRow();
        assertThat(rol).containsEntry("rolname", "huella_app").containsEntry("rolsuper", false)
                .containsEntry("rolbypassrls", false).containsEntry("propias", 0L);
    }

    @RepeatedTest(10)
    void cincuentaHilosEmitenMilFacturasSinHuecos() throws Exception {
        var salida = new CountDownLatch(1);
        List<Future<Integer>> emisiones = new ArrayList<>();
        try (var hilos = Executors.newFixedThreadPool(HILOS)) {
            for (int i = 0; i < FACTURAS; i++) {
                emisiones.add(hilos.submit(() -> {
                    salida.await();
                    return emisor.emitir(empresa, serie, HOY);
                }));
            }
            salida.countDown();
            for (var emision : emisiones) {
                emision.get(); // un fallo en cualquier hilo hace fallar el test
            }
        }
        var recuento = tx.execute(t -> {
            emisor.fijarEmpresa(empresa);
            return jdbc.sql("SELECT count(*) AS n, max(numero) AS mayor, count(DISTINCT numero) AS distintos FROM factura")
                    .query().singleRow();
        });
        assertThat(recuento).containsEntry("n", 1000L).containsEntry("mayor", FACTURAS).containsEntry("distintos", 1000L);
    }

    /** Lee el log de PostgreSQL: es el orden real en el que llegan las sentencias, vengan de JPA o de JdbcClient. */
    @Test
    void lasSentenciasLleganEnElOrdenDelAdr005() throws Exception {
        String inicio = "inicio-" + UUID.randomUUID();
        String fin = "fin-" + UUID.randomUUID();
        jdbc.sql("SELECT '" + inicio + "'").query(String.class).single();
        emisor.emitir(empresa, serie, HOY);
        jdbc.sql("SELECT '" + fin + "'").query(String.class).single();

        String log = POSTGRES.getLogs();
        for (Instant limite = Instant.now().plus(Duration.ofSeconds(10)); !log.contains(fin) && Instant.now().isBefore(limite);) {
            Thread.sleep(100);
            log = POSTGRES.getLogs();
        }
        assertThat(log).contains(inicio, fin);
        String emision = log.substring(log.indexOf(inicio), log.indexOf(fin)).toLowerCase();
        assertThat(emision).containsSubsequence("set_config('huella.empresa_id'", "for update",
                "insert into contador_serie", "insert into factura", "commit");
    }
}
