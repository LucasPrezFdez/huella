package io.github.lucasprezfdez.huella.prototipo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.lucasprezfdez.huella.PostgresDePrueba;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = "spring.flyway.locations=classpath:db/prototipo")
abstract class NumeracionPrototipoTest extends PostgresDePrueba {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 28);
    private static final int HILOS = 50;
    private static final int FACTURAS = 1000;

    @Autowired JdbcClient jdbc;
    @Autowired TransactionTemplate tx;
    @Autowired EntityManager em;

    private final Emisor emisor;
    private final List<String> ordenEsperado;

    NumeracionPrototipoTest(Emisor emisor, String... ordenEsperado) {
        this.emisor = emisor;
        this.ordenEsperado = List.of(ordenEsperado);
    }

    private final UUID empresa = UUID.randomUUID();
    private final UUID serie = UUID.randomUUID();

    private static class FalloProvocado extends RuntimeException { }

    @BeforeEach
    void crearEmpresaConSuSerie() {
        crear(empresa, serie);
    }

    private void crear(UUID unaEmpresa, UUID unaSerie) {
        tx.executeWithoutResult(t -> {
            emisor.fijarEmpresa(unaEmpresa);
            jdbc.sql("INSERT INTO empresa VALUES (?)").param(unaEmpresa).update();
            jdbc.sql("INSERT INTO cabeza_cadena VALUES (?)").param(unaEmpresa).update();
            jdbc.sql("INSERT INTO serie VALUES (?, ?, 'F')").params(unaEmpresa, unaSerie).update();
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
        long inicio = System.nanoTime();
        enParalelo(FACTURAS, i -> emisor.emitir(empresa, serie, HOY, () -> { }));
        System.out.println("MEDIDA " + getClass().getSimpleName() + " 1000 facturas en ms: "
                + (System.nanoTime() - inicio) / 1_000_000);
        assertThat(numerosDe(serie)).containsExactlyElementsOf(del1Al(FACTURAS));
    }

    @RepeatedTest(10)
    void unaDeCadaDiezEmisionesFallaConElNumeroTomadoYNoQuedanHuecos() throws Exception {
        var fallos = new AtomicInteger();
        enParalelo(FACTURAS, i -> {
            try {
                emisor.emitir(empresa, serie, HOY, () -> {
                    if (i % 10 == 0) {
                        throw new FalloProvocado();
                    }
                });
            } catch (FalloProvocado e) {
                fallos.incrementAndGet();
            }
        });
        assertThat(fallos).hasValue(100);
        assertThat(numerosDe(serie)).containsExactlyElementsOf(del1Al(900));
    }

    /** Control: los mismos fallos con una secuencia sí dejan huecos. Demuestra que el test de arriba los vería. */
    @Test
    void conUnaSecuenciaLosMismosFallosDejanHuecos() throws Exception {
        List<Integer> confirmados = Collections.synchronizedList(new ArrayList<>());
        enParalelo(100, i -> {
            try {
                confirmados.add(tx.execute(t -> {
                    int numero = jdbc.sql("SELECT nextval('secuencia_de_control')").query(Integer.class).single();
                    if (i % 10 == 0) {
                        throw new FalloProvocado();
                    }
                    return numero;
                }));
            } catch (FalloProvocado e) {
                // el número se ha perdido: ese es el hueco
            }
        });
        int primero = Collections.min(confirmados);
        int ultimo = Collections.max(confirmados);
        assertThat(confirmados).hasSize(90).doesNotHaveDuplicates();
        assertThat(ultimo - primero + 1).as("hay huecos entre el primero y el último").isGreaterThan(90);
    }

    @Test
    void dosSeriesDeUnaEmpresaEmitenALaVez() throws Exception {
        UUID otraSerie = UUID.randomUUID();
        tx.executeWithoutResult(t -> {
            emisor.fijarEmpresa(empresa);
            jdbc.sql("INSERT INTO serie VALUES (?, ?, 'S')").params(empresa, otraSerie).update();
        });
        enParalelo(400, i -> emisor.emitir(empresa, i % 2 == 0 ? serie : otraSerie, HOY, () -> { }));
        assertThat(numerosDe(serie)).containsExactlyElementsOf(del1Al(200));
        assertThat(numerosDe(otraSerie)).containsExactlyElementsOf(del1Al(200));
    }

    @Test
    void unaEmpresaNoEsperaALaOtra() {
        UUID otraEmpresa = UUID.randomUUID();
        UUID otraSerie = UUID.randomUUID();
        crear(otraEmpresa, otraSerie);
        // Mientras la primera empresa tiene bloqueadas su cabeza y su contador, la otra emite en otro hilo.
        emisor.emitir(empresa, serie, HOY, () -> {
            int numero = CompletableFuture.supplyAsync(() -> tx.execute(t -> {
                jdbc.sql("SET LOCAL lock_timeout = '1s'").update();
                return emisor.emitir(otraEmpresa, otraSerie, HOY, () -> { });
            })).orTimeout(10, TimeUnit.SECONDS).join();
            assertThat(numero).isEqualTo(1);
        });
    }

    /** Control del anterior: dentro de una misma empresa sí se espera, así que el bloqueo existe. */
    @Test
    void dentroDeUnaEmpresaSiSeEspera() {
        emisor.emitir(empresa, serie, HOY, () -> {
            var segunda = CompletableFuture.supplyAsync(() -> tx.execute(t -> {
                jdbc.sql("SET LOCAL lock_timeout = '1s'").update();
                return emisor.emitir(empresa, serie, HOY, () -> { });
            }));
            assertThatThrownBy(() -> segunda.orTimeout(10, TimeUnit.SECONDS).join()).hasStackTraceContaining("lock timeout");
        });
    }

    @Test
    void laEmisionVaEnReadCommitted() {
        emisor.emitir(empresa, serie, HOY, () -> assertThat(
                jdbc.sql("SHOW transaction_isolation").query(String.class).single()).isEqualTo("read committed"));
    }

    @Test
    void jpaYJdbcClientCompartenTransaccionYEmpresa() {
        tx.executeWithoutResult(t -> {
            emisor.emitir(empresa, serie, HOY, () -> { });
            em.flush();
            assertThat(jdbc.sql("SELECT count(*) FROM factura").query(Long.class).single()).isEqualTo(1);
            assertThat(em.createQuery("SELECT count(f) FROM FacturaPrototipo f", Long.class).getSingleResult()).isEqualTo(1);
            assertThat(jdbc.sql("SELECT current_setting('huella.empresa_id')").query(String.class).single())
                    .isEqualTo(em.createNativeQuery("SELECT current_setting('huella.empresa_id')", String.class).getSingleResult())
                    .isEqualTo(empresa.toString());
        });
    }

    private interface Tarea {
        void ejecutar(int i) throws Exception;
    }

    private static void enParalelo(int veces, Tarea tarea) throws Exception {
        var salida = new CountDownLatch(1);
        List<Future<?>> tareas = new ArrayList<>();
        try (var hilos = Executors.newFixedThreadPool(HILOS)) {
            for (int n = 0; n < veces; n++) {
                int i = n;
                tareas.add(hilos.submit(() -> {
                    salida.await();
                    tarea.ejecutar(i);
                    return null;
                }));
            }
            salida.countDown();
            for (var t : tareas) {
                t.get(); // un fallo en cualquier hilo hace fallar el test
            }
        }
    }

    private List<Integer> numerosDe(UUID unaSerie) {
        return tx.execute(t -> {
            emisor.fijarEmpresa(empresa);
            return jdbc.sql("SELECT numero FROM factura WHERE serie_id = ? ORDER BY numero").param(unaSerie)
                    .query(Integer.class).list();
        });
    }

    private static List<Integer> del1Al(int n) {
        return IntStream.rangeClosed(1, n).boxed().toList();
    }

    /** Lee el log de PostgreSQL: es el orden real en el que llegan las sentencias, vengan de JPA o de JdbcClient. */
    @Test
    void lasSentenciasLleganEnElOrdenDelAdr005() throws Exception {
        String inicio = "inicio-" + UUID.randomUUID();
        String fin = "fin-" + UUID.randomUUID();
        emisor.emitir(empresa, serie, HOY, () -> { });
        jdbc.sql("SELECT '" + inicio + "'").query(String.class).single();
        emisor.emitir(empresa, serie, HOY, () -> { });
        jdbc.sql("SELECT '" + fin + "'").query(String.class).single();

        String log = POSTGRES.getLogs();
        for (Instant limite = Instant.now().plus(Duration.ofSeconds(10)); !log.contains(fin) && Instant.now().isBefore(limite);) {
            Thread.sleep(100);
            log = POSTGRES.getLogs();
        }
        assertThat(log).contains(inicio, fin);
        String emision = log.substring(log.indexOf(inicio), log.indexOf(fin)).toLowerCase();
        assertThat(emision).containsSubsequence(ordenEsperado);
        System.out.println("MEDIDA " + getClass().getSimpleName() + " sentencias por emisión: "
                + emision.lines().filter(l -> l.contains("execute ") || l.contains("statement:")).count());
    }
}
