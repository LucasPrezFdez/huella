package io.github.lucasprezfdez.huella.facturacion;

import static io.github.lucasprezfdez.huella.Escenario.linea;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.lucasprezfdez.huella.Api;
import io.github.lucasprezfdez.huella.Datos;
import io.github.lucasprezfdez.huella.Escenario;
import io.github.lucasprezfdez.huella.RelojDePrueba;
import io.github.lucasprezfdez.huella.TestDeAplicacion;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@TestDeAplicacion
class LibroApiTest {

    @Autowired Api api;
    @Autowired Datos datos;
    @Autowired RelojDePrueba reloj;

    private Escenario e;

    @BeforeEach
    void preparar() {
        reloj.fijar("2026-12-31T12:00:00");
        e = new Escenario(api, datos);
        assertThat(api.put(e.administrador, e.ruta + "/clientes/" + e.cliente, Escenario.cliente("89890002E", "=SUMA(A1);\\\"ñ\\\"")).estado()).isEqualTo(200);
        e.emitida(e.completa("15", linea("1", "100", "21"), linea("1", "50.05", "10")));
        var anulada = e.emitida(e.simplificada(linea("1", "10", "21")));
        assertThat(api.post(e.administrador, e.ruta + "/facturas/" + anulada + "/anular", null).estado()).isEqualTo(200);
        e.borrador(e.completa("0", linea("1", "999", "21")));
        reloj.fijar("2027-01-01T12:00:00");
        e.emitida(e.completa("0", linea("1", "7", "21")));
    }

    @AfterEach
    void soltarElReloj() {
        reloj.soltar();
    }

    @Test
    void sumaLoEmitidoEntreLasFechasSinLasAnuladas() {
        var libro = api.get(e.administrador, e.ruta + "/libro?desde=2026-10-01&hasta=2026-12-31");
        assertThat(libro.<List<String>>leer("$.filas[*].numero")).containsExactly("F-2026-000001", "F-2026-000001", "S-2026-000001");
        assertThat(libro.<List<Boolean>>leer("$.filas[*].anulada")).containsExactly(false, false, true);
        assertThat(libro.<String>leer("$.base")).isEqualTo("150.05");
        assertThat(libro.<String>leer("$.cuota")).isEqualTo("26.01");
        assertThat(libro.<String>leer("$.total")).isEqualTo("176.06");
        assertThat(libro.<String>leer("$.retencion")).isEqualTo("22.51");
    }

    @Test
    void elCsvEsParaExcelEnEspanolYNoLlevaFormulas() {
        var csv = new String(api.descargar(e.administrador, e.ruta + "/libro.csv?desde=2026-10-01&hasta=2026-12-31"), StandardCharsets.UTF_8).split("\r\n");
        assertThat(csv[0]).startsWith("\uFEFFFecha;");
        assertThat(csv[1]).isEqualTo("2026-12-31;;F-2026-000001;F1;Emitida;89890002E;\"'=SUMA(A1);\"\"ñ\"\"\";21,00;100,00;21,00");
        assertThat(csv[3]).contains(";Anulada;;\"\";");
    }

    @Test
    void lasFechasTienenQueTenerSentido() {
        assertThat(api.get(e.administrador, e.ruta + "/libro?desde=2026-02-01&hasta=2026-01-01").error("hasta")).isNotBlank();
        assertThat(api.get(e.administrador, e.ruta + "/libro?desde=2020-01-01&hasta=2026-01-01").error("hasta")).contains("un año");
        assertThat(api.get(e.administrador, e.ruta + "/libro?desde=ayer&hasta=2026-01-01").estado()).isEqualTo(400);
        assertThat(api.get(e.administrador, e.ruta + "/libro").estado()).isEqualTo(400);
    }
}
