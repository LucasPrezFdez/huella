package io.github.lucasprezfdez.huella.facturacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;

import io.github.lucasprezfdez.huella.Api;
import io.github.lucasprezfdez.huella.Datos;
import io.github.lucasprezfdez.huella.Escenario;
import io.github.lucasprezfdez.huella.TestDeAplicacion;
import io.github.lucasprezfdez.huella.auditoria.Auditoria;
import io.github.lucasprezfdez.huella.comun.bd.EmpresaActiva;
import io.github.lucasprezfdez.huella.registro.Verificador;
import java.math.BigDecimal;
import java.util.ArrayList;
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
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;
import org.springframework.transaction.support.TransactionTemplate;

/** Criterios de cierre de la numeración (ADR-005), contra el servicio real. */
@TestDeAplicacion
class EmisionTest {

    private static final int HILOS = 50;
    private static final int FACTURAS = 1000;

    @Autowired Api api;
    @Autowired Datos datos;
    @Autowired Borradores borradores;
    @Autowired Emision emision;
    @Autowired Verificador verificador;
    @Autowired JdbcClient jdbc;
    @Autowired TransactionTemplate tx;
    @MockitoSpyBean Auditoria auditoria;

    private Escenario e;

    private static class FalloProvocado extends RuntimeException { }

    @BeforeEach
    void preparar() {
        e = new Escenario(api, datos);
    }

    @RepeatedTest(3)
    void cincuentaHilosEmitenMilFacturasSinHuecos() throws Exception {
        var pendientes = borradores(e, FACTURAS);
        enParalelo(FACTURAS, i -> emitir(e, pendientes.get(i)));
        assertThat(numeros(e.ordinaria)).containsExactlyElementsOf(del1Al(FACTURAS));
        assertThat(cadena()).isEqualTo(new Verificador.Resultado(true, FACTURAS, List.of()));
    }

    @RepeatedTest(3)
    void unaDeCadaDiezFallaConElNumeroTomadoYNoQuedanHuecos() throws Exception {
        var pendientes = borradores(e, FACTURAS);
        var intentos = new AtomicInteger();
        doAnswer(llamada -> {
            if (intentos.incrementAndGet() % 10 == 0) {
                throw new FalloProvocado();
            }
            return llamada.callRealMethod();
        }).when((Auditoria) AopTestUtils.getUltimateTargetObject(auditoria)).anotar(eq("Factura emitida"), any());

        var fallos = new AtomicInteger();
        enParalelo(FACTURAS, i -> {
            try {
                emitir(e, pendientes.get(i));
            } catch (FalloProvocado fallo) {
                fallos.incrementAndGet();
            }
        });
        assertThat(fallos).hasValue(100);
        assertThat(numeros(e.ordinaria)).containsExactlyElementsOf(del1Al(900));
        assertThat(cadena()).isEqualTo(new Verificador.Resultado(true, 900, List.of()));
    }

    @Test
    void unaEmpresaNoEsperaALaOtraPeroDentroDeUnaSiSeEspera() throws Exception {
        var otra = new Escenario(api, datos);
        var deOtra = borradores(otra, 1).getFirst();
        var mias = borradores(e, 2);
        EmpresaActiva.en(e.empresa, () -> tx.execute(t -> {
            emision.emitir(e.empresa, mias.get(0), 0); // sin confirmar: conserva sus bloqueos
            assertThat(enOtroHilo(otra, deOtra).join().getNumSerie()).endsWith("-000001");
            assertThatThrownBy(() -> enOtroHilo(e, mias.get(1)).join()).hasStackTraceContaining("lock timeout");
            return null;
        }));
    }

    @Test
    void laBaseDeDatosNoDejaTocarUnaFacturaEmitida() throws Exception {
        var id = borradores(e, 1).getFirst();
        var otro = borradores(e, 1).getFirst();
        emitir(e, id);
        for (String sql : List.of(
                "UPDATE factura SET total = 0 WHERE id = ?",
                "UPDATE factura SET estado = 'BORRADOR', num_serie = NULL WHERE id = ?",
                "UPDATE factura SET estado = 'ANULADA', total = 0 WHERE id = ?",
                "UPDATE linea_factura SET precio = 0 WHERE factura_id = ?",
                "UPDATE linea_factura SET factura_id = '" + otro + "', orden = 99 WHERE factura_id = ?",
                "DELETE FROM linea_factura WHERE factura_id = ?",
                "DELETE FROM factura WHERE id = ?")) {
            assertThatThrownBy(() -> EmpresaActiva.en(e.empresa, () -> tx.execute(t -> jdbc.sql(sql).param(id).update())))
                    .as(sql).hasStackTraceContaining(sql.startsWith("DELETE FROM factura") ? "permission denied" : "no se puede");
        }
    }

    private Verificador.Resultado cadena() {
        return EmpresaActiva.en(e.empresa, () -> verificador.verificar());
    }

    private CompletableFuture<Factura> enOtroHilo(Escenario s, UUID id) {
        return CompletableFuture.supplyAsync(() -> EmpresaActiva.en(s.empresa, () -> tx.execute(t -> {
            jdbc.sql("SET LOCAL lock_timeout = '1s'").update();
            return emision.emitir(s.empresa, id, 0);
        }))).orTimeout(20, TimeUnit.SECONDS);
    }

    private void emitir(Escenario s, UUID id) {
        EmpresaActiva.en(s.empresa, () -> emision.emitir(s.empresa, id, 0));
    }

    private List<UUID> borradores(Escenario s, int cuantos) throws Exception {
        var ids = new UUID[cuantos];
        var linea = new Borradores.DatosLinea("Trabajo", BigDecimal.ONE, BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.valueOf(21));
        var contenido = new Borradores.Datos(TipoFactura.F1, s.ordinaria, s.cliente, null, null, BigDecimal.ZERO, null, List.of(linea));
        enParalelo(cuantos, i -> ids[i] = EmpresaActiva.en(s.empresa, () -> borradores.crear(s.empresa, contenido)).getId());
        return List.of(ids);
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

    private List<Integer> numeros(UUID serie) {
        return EmpresaActiva.en(e.empresa, () -> tx.execute(t -> jdbc.sql("SELECT numero FROM factura WHERE serie_id = ? AND numero IS NOT NULL ORDER BY numero")
                .param(serie).query(Integer.class).list()));
    }

    private static List<Integer> del1Al(int n) {
        return IntStream.rangeClosed(1, n).boxed().toList();
    }
}
