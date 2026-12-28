package io.github.lucasprezfdez.huella.facturacion;

import static io.github.lucasprezfdez.huella.Escenario.linea;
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

@TestDeAplicacion
class FacturasApiTest {

    @Autowired Api api;
    @Autowired Datos datos;
    @Autowired RelojDePrueba reloj;

    private Escenario e;

    @BeforeEach
    void preparar() {
        reloj.fijar("2026-12-28T12:00:00");
        e = new Escenario(api, datos);
    }

    @AfterEach
    void soltarElReloj() {
        reloj.soltar();
    }

    @Test
    void elServidorCalculaLosTotalesYVanComoTexto() {
        var f = e.ver(e.borrador(e.completa("15", linea("3", "33.333333", "21"), linea("1", "50", "10"))));
        assertThat(f.<String>leer("$.estado")).isEqualTo("BORRADOR");
        assertThat(f.<List<String>>leer("$.totales.desgloses[*].cuota")).containsExactly("21.00", "5.00");
        assertThat(f.<String>leer("$.totales.base")).isEqualTo("150.00");
        assertThat(f.<String>leer("$.totales.total")).isEqualTo("176.00");
        assertThat(f.<String>leer("$.totales.retencion")).isEqualTo("22.50");
        assertThat(f.<String>leer("$.totales.aPagar")).isEqualTo("153.50");
        var cuenta = api.post(e.administrador, e.ruta + "/facturas/calcular",
                "{\"retencion\":\"0\",\"lineas\":[{\"cantidad\":\"1\",\"precio\":\"0.005\",\"descuento\":\"0\",\"tipoIva\":\"21\"}]}");
        assertThat(cuenta.<List<String>>leer("$.lineas")).containsExactly("0.01");
    }

    @Test
    void unBorradorSeCambiaYNoSePisaElCambioDeOtraPersona() {
        var id = e.borrador(e.completa("0", linea("1", "10", "21")));
        var ruta = e.ruta + "/facturas/" + id;
        assertThat(api.put(e.administrador, ruta, e.completa("0", linea("2", "10", "21"))).<String>leer("$.totales.total")).isEqualTo("24.20");
        assertThat(api.put(e.administrador, ruta, e.completa("0", linea("9", "10", "21"))).estado()).isEqualTo(409); // sigue con la versión 0
        assertThat(e.ver(id).<String>leer("$.totales.total")).isEqualTo("24.20");
    }

    @Test
    void unBorradorValidaSusDatos() {
        assertThat(crear(e.completa("0", linea("0", "10", "21"))).error("lineas[0].cantidad")).contains("mayor que cero");
        assertThat(crear(e.completa("0", linea("1", "10", "18"))).error("lineas[0].tipoIva")).contains("vigente");
        assertThat(crear(e.completa("19", linea("1", "10", "21"))).error("retencion")).isNotBlank();
        assertThat(crear(e.completa("0", linea("999999999", "999999999", "21"))).error("lineas")).contains("demasiado grande");
        assertThat(crear(e.completa("0", linea("1", "10", "21")).replace("\"F1\"", "\"F2\"")).error("serieId")).isNotBlank();
        assertThat(crear(e.completa("0", linea("1", "10", "21")).replace("\"F1\"", "\"R1\"")).error("tipo")).isNotBlank();
        var otra = new Escenario(api, datos);
        assertThat(crear(e.completa("0", linea("1", "10", "21")).replace(e.cliente.toString(), otra.cliente.toString())).error("clienteId"))
                .isEqualTo("No existe ese cliente");
        assertThat(crear(e.completa("0", linea("1", "10", "21")).replace(e.ordinaria.toString(), otra.ordinaria.toString())).error("serieId"))
                .isEqualTo("No existe esa serie");
    }

    @Test
    void unBorradorDescartadoNoGastaNumeroYNoSeBorra() {
        var descartado = e.borrador(e.completa("0", linea("1", "10", "21")));
        assertThat(api.post(e.administrador, e.ruta + "/facturas/" + descartado + "/descartar", "{\"version\":0}").estado()).isEqualTo(204);
        assertThat(e.ver(descartado).<String>leer("$.estado")).isEqualTo("DESCARTADA");
        assertThat(e.emitir(descartado).estado()).isEqualTo(409);
        assertThat(e.ver(e.emitida(e.completa("0", linea("1", "10", "21")))).<String>leer("$.numero")).isEqualTo("F-2026-000001");
        assertThat(api.get(e.administrador, e.ruta + "/facturas").<Integer>leer("$.total")).isEqualTo(1);
        assertThat(api.get(e.administrador, e.ruta + "/facturas?estado=DESCARTADA").<Integer>leer("$.total")).isEqualTo(1);
    }

    @Test
    void descartarNoTiraLoQueOtraPersonaAcabaDeGuardar() {
        var id = e.borrador(e.completa("0", linea("1", "10", "21")));
        var ruta = e.ruta + "/facturas/" + id;
        assertThat(api.put(e.administrador, ruta, e.completa("0", linea("2", "10", "21"))).estado()).isEqualTo(200);
        assertThat(api.post(e.administrador, ruta + "/descartar", "{\"version\":0}").estado()).isEqualTo(409);
        assertThat(e.ver(id).<String>leer("$.estado")).isEqualTo("BORRADOR");
    }

    @Test
    void unTipoDeIvaQueNoEstaVigenteElDiaDeEmitirNoGastaNumero() {
        var id = e.borrador(e.completa("0", linea("1", "10", "21")));
        reloj.fijar("2012-08-31T12:00:00"); // el 21 % empieza al día siguiente
        assertThat(e.emitir(id).error("lineas[0].tipoIva")).contains("vigente");
        reloj.fijar("2012-09-01T12:00:00");
        assertThat(e.emitir(id).<String>leer("$.numero")).isEqualTo("F-2012-000001");
    }

    @Test
    void unRegistroNuncaPideElCampoDeLosImportesDeCienMillones() {
        assertThat(crear(e.completa("0", linea("1", "82644628.10", "21"))).error("lineas")).contains("demasiado grande"); // 100.000.000,00 €
        assertThat(crear(e.completa("0", linea("1", "82644628.09", "21"))).estado()).isEqualTo(201); // 99.999.999,99 €
    }

    @Test
    void loQueNoSePuedeEmitirNoGastaNumero() {
        var sinCliente = e.borrador(e.completa("0", linea("1", "10", "21")).replace("\"clienteId\":\"" + e.cliente + "\",", ""));
        assertThat(e.emitir(sinCliente).error("clienteId")).isNotBlank();
        assertThat(e.emitir(e.borrador(e.completa("0"))).error("lineas")).isNotBlank();
        assertThat(e.emitir(e.borrador(e.simplificada(linea("1", "330.59", "21")))).error("lineas")).contains("400 €"); // 400,01 €
        assertThat(e.ver(e.emitida(e.simplificada(linea("1", "330.58", "21")))).<String>leer("$.numero")).isEqualTo("S-2026-000001"); // 400,00 €
        assertThat(e.ver(e.emitida(e.completa("0", linea("1", "10", "21")))).<String>leer("$.numero")).isEqualTo("F-2026-000001");
    }

    @Test
    void unaFacturaEmitidaNoCambiaAunqueCambienElClienteYLaEmpresa() {
        var id = e.emitida(e.completa("0", linea("1", "10", "21")));
        var antes = e.ver(id);
        assertThat(api.put(e.administrador, e.ruta + "/facturas/" + id, e.completa("0", linea("9", "10", "21")).replace(":0,", ":1,")).estado())
                .isEqualTo(409);
        assertThat(api.put(e.administrador, e.ruta + "/clientes/" + e.cliente, Escenario.cliente("89890002E", "Otro nombre")).estado()).isEqualTo(200);
        assertThat(api.put(e.administrador, e.ruta,
                "{\"razonSocial\":\"Otra\",\"domicilio\":\"Otro\",\"codigoPostal\":\"28001\",\"municipio\":\"Madrid\"}").estado()).isEqualTo(200);
        assertThat(e.ver(id)).isEqualTo(antes);
        assertThat(antes.<String>leer("$.cliente.nombre")).isEqualTo("Cliente de prueba");
        assertThat(antes.<String>leer("$.emisor.nombre")).isEqualTo("Empresa de prueba");
    }

    @Test
    void emitirDosVecesALaVezDaUnaSolaFactura() {
        for (int i = 1; i <= 10; i++) {
            var id = e.borrador(e.completa("0", linea("1", "10", "21")));
            assertThat(api.aLaVez(4, e.administrador, e.ruta + "/facturas/" + id + "/emitir", "{\"version\":0}")).containsExactly(200, 409, 409, 409);
            assertThat(e.ver(id).<String>leer("$.numero")).isEqualTo("F-2026-%06d".formatted(i));
        }
    }

    @Test
    void elPrimerNumeroDelAnoEsElUnoYConElRelojAtrasNoSeEmite() {
        reloj.fijar("2026-12-31T23:59:59");
        e.emitida(e.completa("0", linea("1", "10", "21")));
        assertThat(e.ver(e.emitida(e.completa("0", linea("1", "10", "21")))).<String>leer("$.numero")).isEqualTo("F-2026-000002");
        reloj.fijar("2027-01-01T00:00:01");
        assertThat(e.ver(e.emitida(e.completa("0", linea("1", "10", "21")))).<String>leer("$.numero")).isEqualTo("F-2027-000001");

        reloj.fijar("2027-01-02T10:00:00");
        e.emitida(e.completa("0", linea("1", "10", "21")));
        var pendiente = e.borrador(e.completa("0", linea("1", "10", "21")));
        reloj.fijar("2027-01-01T10:00:00");
        assertThat(e.emitir(pendiente).estado()).isEqualTo(409);
        reloj.fijar("2026-12-31T23:59:59");
        assertThat(e.emitir(pendiente).estado()).as("tampoco si vuelve al año anterior").isEqualTo(409);
        reloj.fijar("2027-01-02T10:00:01");
        assertThat(e.emitir(pendiente).<String>leer("$.numero")).isEqualTo("F-2027-000003");
    }

    @Test
    void unAbonoTotalDejaACeroCadaTipoDeIvaYLaRetencion() {
        var original = e.emitida(e.completa("15", linea("3", "0.335", "21"), linea("7", "1.115", "10"), linea("1", "2.225", "4")));
        var abono = rectificar(original, "R1", e.rectificativa);
        assertThat(e.emitir(abono).<String>leer("$.numero")).isEqualTo("R-2026-000001");
        var a = e.ver(original);
        var b = e.ver(abono);
        for (String campo : List.of("base", "cuota", "total", "retencion", "aPagar")) {
            assertThat(b.<String>leer("$.totales." + campo)).as(campo).isEqualTo("-" + a.<String>leer("$.totales." + campo));
        }
        for (int i = 0; i < 3; i++) {
            assertThat(b.<String>leer("$.totales.desgloses[" + i + "].cuota")).isEqualTo("-" + a.<String>leer("$.totales.desgloses[" + i + "].cuota"));
        }
        assertThat(b.<String>leer("$.rectifica.numero")).isEqualTo("F-2026-000001");
        assertThat(a.<String>leer("$.rectificativa.numero")).isEqualTo("R-2026-000001");
    }

    @Test
    void unaRectificativaVaAlMismoNifQueLaFacturaQueCorrige() {
        var original = e.emitida(e.completa("0", linea("1", "10", "21")));
        var otra = e.emitida(e.completa("0", linea("1", "10", "21")));
        api.put(e.administrador, e.ruta + "/clientes/" + e.cliente, Escenario.cliente("89890002E", "Nombre corregido"));
        var abono = rectificar(original, "R1", e.rectificativa);
        assertThat(e.ver(abono).<String>leer("$.cliente.nombre")).isEqualTo("Nombre corregido");

        assertThat(api.put(e.administrador, e.ruta + "/clientes/" + e.cliente, Escenario.cliente("89890001K", "Otra persona")).estado()).isEqualTo(200);
        assertThat(e.emitir(abono).estado()).isEqualTo(200);
        assertThat(e.ver(abono).<String>leer("$.cliente.nif")).isEqualTo("89890002E");
        assertThat(e.ver(abono).<String>leer("$.cliente.nombre")).isEqualTo("Cliente de prueba");
        assertThat(e.ver(rectificar(otra, "R1", e.rectificativa)).<String>leer("$.cliente.nif")).isEqualTo("89890002E");
    }

    @Test
    void unaFacturaDePruebasNoSeRectifica() {
        var pruebas = e.serie("PRU", "PRUEBAS");
        var id = e.emitida(e.completa("0", linea("1", "10", "21")).replace(e.ordinaria.toString(), pruebas.toString()));
        assertThat(api.post(e.administrador, rutaDeRectificar(id), e.rectificativa("R1", e.rectificativa)).estado()).isEqualTo(409);
        assertThat(api.post(e.administrador, e.ruta + "/facturas/" + id + "/anular", null).estado()).isEqualTo(200);
    }

    @Test
    void laFechaDeLaOperacionNoPuedeSerAbsurda() {
        var abono = rectificar(e.emitida(e.completa("0", linea("1", "10", "21"))), "R1", e.rectificativa);
        String cuerpo = """
                {"tipo":"R1","serieId":"%s","retencion":"0","motivo":"Devolución","version":0,"fechaOperacion":"%s","lineas":[%s]}""";
        assertThat(api.put(e.administrador, e.ruta + "/facturas/" + abono, cuerpo.formatted(e.rectificativa, "0026-12-28", linea("-1", "10", "21")))
                .error("fechaOperacion")).contains("20 años");
        assertThat(api.put(e.administrador, e.ruta + "/facturas/" + abono, cuerpo.formatted(e.rectificativa, "2026-12-27", linea("-1", "10", "21")))
                .estado()).isEqualTo(200);
    }

    @Test
    void cadaFacturaSeCorrigeUnaVezYConSuTipo() {
        var completa = e.emitida(e.completa("0", linea("2", "10", "21")));
        var simple = e.emitida(e.simplificada(linea("1", "10", "21")));
        assertThat(api.post(e.administrador, rutaDeRectificar(completa), e.rectificativa("R5", e.rectificativaSimplificada)).error("tipo")).contains("R1 o R4");
        assertThat(api.post(e.administrador, rutaDeRectificar(simple), e.rectificativa("R1", e.rectificativa)).error("tipo")).contains("R5");
        assertThat(api.post(e.administrador, rutaDeRectificar(completa), e.rectificativa("R1", e.ordinaria)).error("serieId")).isNotBlank();
        rectificar(simple, "R5", e.rectificativaSimplificada);

        assertThat(api.aLaVez(4, e.administrador, rutaDeRectificar(completa), e.rectificativa("R4", e.rectificativa))).containsExactly(201, 409, 409, 409);
        UUID abono = UUID.fromString(e.ver(completa).leer("$.rectificativa.id"));
        String parcial = """
                {"tipo":"R4","serieId":"%s","retencion":"0","motivo":"Una unidad menos","version":0,"lineas":[%s]}""";
        assertThat(api.put(e.administrador, e.ruta + "/facturas/" + abono, parcial.formatted(e.rectificativa, linea("-3", "10", "21"))).error("lineas"))
                .contains("Abonas más");
        assertThat(api.put(e.administrador, e.ruta + "/facturas/" + abono, parcial.formatted(e.rectificativa, linea("-1", "10", "10"))).error("lineas[0].tipoIva"))
                .isNotBlank();
        assertThat(api.put(e.administrador, e.ruta + "/facturas/" + abono, parcial.formatted(e.rectificativa, linea("-1", "10", "21"))).<String>leer("$.totales.total"))
                .isEqualTo("-12.10");
        assertThat(e.emitir(abono).estado()).isEqualTo(200);
        assertThat(api.post(e.administrador, rutaDeRectificar(abono), e.rectificativa("R1", e.rectificativa)).estado()).isEqualTo(409);
    }

    private UUID rectificar(UUID original, String tipo, UUID serie) {
        return api.crear(e.administrador, rutaDeRectificar(original), e.rectificativa(tipo, serie));
    }

    private String rutaDeRectificar(UUID factura) {
        return e.ruta + "/facturas/" + factura + "/rectificar";
    }

    private Api.Respuesta crear(String cuerpo) {
        return api.post(e.administrador, e.ruta + "/facturas", cuerpo);
    }
}
