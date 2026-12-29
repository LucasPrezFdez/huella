package io.github.lucasprezfdez.huella.facturacion;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.lucasprezfdez.huella.Api;
import io.github.lucasprezfdez.huella.Datos;
import io.github.lucasprezfdez.huella.Escenario;
import io.github.lucasprezfdez.huella.RelojDePrueba;
import io.github.lucasprezfdez.huella.TestDeAplicacion;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Cobros, saldos y la página de inicio (ADR-015). */
@TestDeAplicacion
class CobrosTest {

    @Autowired Api api;
    @Autowired Datos datos;
    @Autowired RelojDePrueba reloj;

    private Escenario e;

    @BeforeEach
    void preparar() {
        reloj.fijar("2026-06-10T12:00:00");
        e = new Escenario(api, datos);
    }

    @AfterEach
    void soltar() {
        reloj.soltar();
    }

    /** 100 € más IVA: 121 € a treinta días. */
    private UUID aTreintaDias() {
        return e.emitida(e.completa("0", Escenario.linea("1", "100", "21")).replace("\"version\":0", "\"version\":0,\"diasPago\":30"));
    }

    private String ruta(UUID factura) {
        return e.ruta + "/facturas/" + factura + "/cobros";
    }

    private static String cobro(String importe) {
        return "{\"fecha\":\"2026-06-10\",\"importe\":\"" + importe + "\",\"medio\":\"TRANSFERENCIA\"}";
    }

    private Api.Respuesta cobrar(UUID factura, String importe) {
        return api.post(e.administrador, ruta(factura), cobro(importe));
    }

    private void comprobar(UUID factura, String estado, String pendiente) {
        var r = api.get(e.administrador, ruta(factura));
        assertThat(r.<String>leer("$.estado")).isEqualTo(estado);
        assertThat(r.<String>leer("$.pendiente")).isEqualTo(pendiente);
    }

    @Test
    void seCobraPorPartesHastaDejarlaACeroYUnCobroMalPuestoSeQuita() {
        var f = aTreintaDias();
        comprobar(f, "PENDIENTE", "121.00");
        assertThat(cobrar(f, "21").estado()).isEqualTo(204);
        comprobar(f, "PARCIAL", "100.00");
        assertThat(cobrar(f, "100.01").error("importe")).contains("más de lo que queda");
        assertThat(cobrar(f, "-1").error("importe")).contains("mayor que cero");
        assertThat(cobrar(f, "0").error("importe")).isNotBlank();
        assertThat(api.post(e.administrador, ruta(f), cobro("1").replace("06-10", "06-11")).error("fecha")).contains("posterior a hoy");
        assertThat(cobrar(f, "100").estado()).isEqualTo(204);
        comprobar(f, "COBRADA", "0.00");
        assertThat(cobrar(f, "1").estado()).isEqualTo(409);

        String primero = api.get(e.administrador, ruta(f)).leer("$.cobros[0].id");
        assertThat(borrar(f, primero)).isEqualTo(204);
        assertThat(borrar(f, primero)).isEqualTo(404);
        comprobar(f, "PARCIAL", "21.00");
    }

    private int borrar(UUID factura, String cobro) {
        return api.quitar(e.administrador, ruta(factura) + "/" + cobro).estado();
    }

    @Test
    void dosCobrosALaVezNoSumanMasDeLoQueSeDebe() {
        var f = aTreintaDias();
        assertThat(api.aLaVez(6, e.administrador, ruta(f), cobro("121"))).containsExactly(204, 409, 409, 409, 409, 409);
        comprobar(f, "COBRADA", "0.00");
    }

    @Test
    void venceElDiaDespuesDelPlazoYSeFiltra() {
        var f = aTreintaDias();
        assertThat(e.ver(f).<String>leer("$.vencimiento")).isEqualTo("2026-07-10");
        reloj.fijar("2026-07-10T12:00:00");
        comprobar(f, "PENDIENTE", "121.00");
        reloj.fijar("2026-07-11T12:00:00");
        comprobar(f, "VENCIDA", "121.00");
        assertThat(encontradas("VENCIDA")).containsExactly(f.toString());
        assertThat(encontradas("PENDIENTE")).containsExactly(f.toString());
        assertThat(encontradas("COBRADA")).isEmpty();
        cobrar(f, "121");
        assertThat(encontradas("VENCIDA")).isEmpty();
        assertThat(encontradas("COBRADA")).containsExactly(f.toString());
    }

    private List<String> encontradas(String cobro) {
        return api.get(e.administrador, e.ruta + "/facturas?cobro=" + cobro).leer("$.elementos[*].id");
    }

    @Test
    void laRectificativaAjustaElSaldoYLoCobradoDeMasSeDevuelve() {
        var f = aTreintaDias();
        cobrar(f, "121");
        var r = api.crear(e.administrador, e.ruta + "/facturas/" + f + "/rectificar", e.rectificativa("R1", e.rectificativa));
        comprobar(f, "COBRADA", "0.00"); // un borrador no cambia nada
        assertThat(e.emitir(r).estado()).isEqualTo(200);
        comprobar(f, "A_DEVOLVER", "-121.00");
        assertThat(api.get(e.administrador, ruta(r)).<Object>leer("$.estado")).isNull();
        assertThat(cobrar(r, "1").estado()).isEqualTo(409);
        assertThat(cobrar(f, "10").error("importe")).contains("negativo");
        assertThat(cobrar(f, "-121").estado()).isEqualTo(204);
        comprobar(f, "SALDADA", "0.00");
    }

    @Test
    void noSeCobranLosBorradoresNiSeAnulaLoCobrado() {
        assertThat(cobrar(e.borrador(e.completa("0", Escenario.linea("1", "100", "21"))), "1").estado()).isEqualTo(409);
        var f = aTreintaDias();
        cobrar(f, "1");
        assertThat(api.post(e.administrador, e.ruta + "/facturas/" + f + "/anular", null).estado()).isEqualTo(409);
        borrar(f, api.get(e.administrador, ruta(f)).leer("$.cobros[0].id"));
        assertThat(api.post(e.administrador, e.ruta + "/facturas/" + f + "/anular", null).estado()).isEqualTo(200);
        assertThat(cobrar(f, "1").estado()).isEqualTo(409);
    }

    @Test
    void elPlazoSeCompruebaYLasRectificativasNoLoLlevan() {
        String con = e.completa("0", Escenario.linea("1", "100", "21"));
        assertThat(api.post(e.administrador, e.ruta + "/facturas", con.replace("\"version\":0", "\"diasPago\":366")).error("diasPago")).contains("365");
        assertThat(e.ver(e.emitida(con)).<Object>leer("$.vencimiento")).isNull();
    }

    @Test
    void elInicioResumeSoloLoDeEstaEmpresa() {
        var otra = new Escenario(api, datos);
        otra.emitida(otra.completa("0", Escenario.linea("1", "5000", "21")));
        assertThat(inicio().<Boolean>leer("$.sinFacturas")).isTrue();

        reloj.fijar("2026-04-01T12:00:00");
        e = new Escenario(api, datos);
        var vieja = aTreintaDias();
        reloj.fijar("2026-06-10T12:00:00");
        cobrar(vieja, "21");
        var nueva = aTreintaDias();
        var corregida = aTreintaDias();
        e.emitir(api.crear(e.administrador, e.ruta + "/facturas/" + corregida + "/rectificar", e.rectificativa("R1", e.rectificativa)));
        var pruebas = e.serie("PRU", "PRUEBAS");
        e.emitida(e.completa("0", Escenario.linea("1", "900", "21")).replace(e.ordinaria.toString(), pruebas.toString()));
        e.borrador(e.completa("0", Escenario.linea("1", "1", "21")));

        var r = inicio();
        assertThat(r.<List<String>>leer("$.meses[*].mes")).hasSize(12).startsWith("2025-07").endsWith("2026-06");
        assertThat(r.<List<String>>leer("$.meses[*].base")).endsWith("100.00", "0.00", "100.00"); // la rectificada y la de pruebas no suman
        assertThat(r.<String>leer("$.esteAnio")).isEqualTo("200.00");
        assertThat(r.<Integer>leer("$.porCobrar.facturas")).isEqualTo(2);
        assertThat(r.<String>leer("$.porCobrar.importe")).isEqualTo("221.00");
        assertThat(r.<String>leer("$.vencido.importe")).isEqualTo("100.00");
        assertThat(r.<Integer>leer("$.borradores")).isEqualTo(1);
        assertThat(r.<List<String>>leer("$.urgentes[*].facturaId")).containsExactly(vieja.toString(), nueva.toString());
    }

    @Test
    void elInicioSumaLoCobradoEsteAnioConLasDevolucionesRestando() {
        assertThat(inicio().<String>leer("$.cobradoEsteAnio")).isEqualTo("0.00");
        var f = aTreintaDias();
        api.post(e.administrador, ruta(f), cobro("50").replace("2026-06-10", "2025-12-31"));
        cobrar(f, "71");
        assertThat(inicio().<String>leer("$.cobradoEsteAnio")).isEqualTo("71.00");
        e.emitir(api.crear(e.administrador, e.ruta + "/facturas/" + f + "/rectificar", e.rectificativa("R1", e.rectificativa)));
        cobrar(f, "-21");
        assertThat(inicio().<String>leer("$.cobradoEsteAnio")).isEqualTo("50.00");
    }

    @Test
    void elListadoSeFiltraSeOrdenaYSusSumasCuentanTodasLasPaginas() {
        reloj.fijar("2026-05-01T12:00:00");
        var vieja = aTreintaDias();
        reloj.fijar("2026-06-10T12:00:00");
        cobrar(vieja, "21");
        var grande = e.emitida(e.completa("0", Escenario.linea("1", "1000", "21")).replace("\"version\":0", "\"version\":0,\"diasPago\":60"));
        reloj.fijar("2026-06-10T12:01:00");
        var sinCliente = e.emitida(e.simplificada(Escenario.linea("1", "10", "21")));
        reloj.fijar("2026-06-10T12:02:00");
        var borrador = e.borrador(e.completa("0", Escenario.linea("1", "7", "21")));

        assertThat(listado("")).containsExactly(texto(borrador, sinCliente, grande, vieja));
        assertThat(listado("orden=VENCIMIENTO")).startsWith(texto(vieja, grande));
        assertThat(listado("orden=IMPORTE")).containsExactly(texto(grande, vieja, sinCliente, borrador));
        assertThat(listado("desde=2026-05-02&hasta=2026-06-10")).containsExactly(texto(sinCliente, grande));
        assertThat(listado("clienteId=" + e.cliente)).containsExactly(texto(borrador, grande, vieja));

        var sumas = api.get(e.administrador, e.ruta + "/facturas/sumas?size=1");
        assertThat(sumas.<Integer>leer("$.facturas")).isEqualTo(4);
        assertThat(sumas.<String>leer("$.total")).isEqualTo("1343.10"); // el borrador no cuenta
        assertThat(sumas.<String>leer("$.pendiente")).isEqualTo("1322.10");
        assertThat(sumas.<String>leer("$.vencido")).isEqualTo("100.00");
        assertThat(api.get(e.administrador, e.ruta + "/facturas/sumas?texto=nada-de-esto").<String>leer("$.total")).isEqualTo("0.00");

        var saldos = api.get(e.administrador, e.ruta + "/facturas/saldos-por-cliente");
        assertThat(saldos.<List<String>>leer("$[*].clienteId")).containsExactly(e.cliente.toString());
        assertThat(saldos.<List<String>>leer("$[*].pendiente")).containsExactly("1310.00");
        assertThat(saldos.<List<String>>leer("$[*].vencido")).containsExactly("100.00");
    }

    private List<String> listado(String filtro) {
        return api.get(e.administrador, e.ruta + "/facturas?" + filtro).leer("$.elementos[*].id");
    }

    private static String[] texto(UUID... ids) {
        return java.util.Arrays.stream(ids).map(UUID::toString).toArray(String[]::new);
    }

    @Test
    void elHistorialDeUnaFacturaSoloLlevaLoSuyo() {
        var una = aTreintaDias();
        aTreintaDias();
        cobrar(una, "21");
        api.crear(e.administrador, e.ruta + "/facturas/" + una + "/rectificar", e.rectificativa("R1", e.rectificativa));
        String numero = e.ver(una).leer("$.numero");
        assertThat(api.get(e.administrador, e.ruta + "/auditoria?factura=" + numero).<List<String>>leer("$.elementos[*].accion"))
                .containsExactly("Rectificativa creada", "Cobro anotado", "Factura emitida");
    }

    private Api.Respuesta inicio() {
        return api.get(e.administrador, e.ruta + "/inicio");
    }
}
