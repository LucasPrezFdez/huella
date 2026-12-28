package io.github.lucasprezfdez.huella.catalogo;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.lucasprezfdez.huella.Api;
import io.github.lucasprezfdez.huella.Datos;
import io.github.lucasprezfdez.huella.Escenario;
import io.github.lucasprezfdez.huella.TestDeAplicacion;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

@TestDeAplicacion
class CatalogoApiTest {

    @Autowired Api api;
    @Autowired Datos datos;

    private Escenario e;

    @BeforeEach
    void preparar() {
        e = new Escenario(api, datos);
    }

    @Test
    void unNifNoSeRepiteEnUnaEmpresaPeroSiEnOtra() {
        assertThat(api.post(e.administrador, e.ruta + "/clientes", Escenario.cliente("89890002e", "Otro")).error("nif")).contains("Ya tienes");
        new Escenario(api, datos); // crea en otra empresa un cliente con el mismo NIF
    }

    @Test
    void unClienteSeBuscaSeCambiaYValidaElNif() {
        var cambiado = api.put(e.administrador, e.ruta + "/clientes/" + e.cliente, Escenario.cliente("89890002E", "Panadería Ñandú"));
        assertThat(cambiado.estado()).isEqualTo(200);
        assertThat(api.get(e.administrador, e.ruta + "/clientes?texto=ÑAND").<List<String>>leer("$.elementos[*].nombre")).containsExactly("Panadería Ñandú");
        String nif = api.get(e.administrador, e.ruta + "/clientes?texto=ÑAND").leer("$.elementos[0].nif");
        assertThat(api.get(e.administrador, e.ruta + "/clientes?texto=" + nif.substring(1).toLowerCase()).<List<String>>leer("$.elementos[*].nombre"))
                .as("también por parte del NIF").containsExactly("Panadería Ñandú");
        assertThat(api.post(e.administrador, e.ruta + "/clientes", Escenario.cliente("89890001Z", "Mal")).estado()).isEqualTo(400);
        assertThat(api.get(e.administrador, e.ruta + "/auditoria").<List<String>>leer("$.elementos[*].accion"))
                .contains("Cliente creado", "Cliente cambiado", "Serie creada");
    }

    @Test
    void unProductoGuardaSuPrecioConSeisDecimales() {
        var id = api.crear(e.administrador, e.ruta + "/productos", "{\"nombre\":\"Tornillo\",\"precio\":\"0.012345\",\"claseIva\":\"GENERAL\"}");
        assertThat(api.get(e.administrador, e.ruta + "/productos/" + id).<String>leer("$.precio")).isEqualTo("0.012345");
        assertThat(api.put(e.administrador, e.ruta + "/productos/" + id, "{\"nombre\":\"Tornillo\",\"precio\":\"-1\",\"claseIva\":\"GENERAL\"}")
                .error("precio")).isEqualTo("No puede ser negativo");
    }

    @Test
    void losTiposDeIvaSonLosVigentesEseDia() {
        assertThat(api.get(e.administrador, e.ruta + "/tipos-iva").<List<String>>leer("$[*].porcentaje")).containsExactly("21.00", "10.00", "4.00");
        assertThat(api.get(e.administrador, e.ruta + "/tipos-iva?dia=2010-01-01").<List<String>>leer("$[*].porcentaje")).containsExactly("4.00");
    }

    @ParameterizedTest
    @CsvSource({"f,ORDINARIA", "F-1,ORDINARIA", "Ñ,ORDINARIA", "ABCDEFGHIJK,ORDINARIA", "F,ORDINARIA", "PRUEBA,ORDINARIA", "X,PRUEBAS"})
    void unaSerieConElCodigoMalNoSeCrea(String codigo, String tipo) {
        var respuesta = api.post(e.administrador, e.ruta + "/series", "{\"codigo\":\"" + codigo + "\",\"tipo\":\"" + tipo + "\"}");
        assertThat(respuesta.estado()).isEqualTo(400);
        assertThat(respuesta.error("codigo")).isNotBlank();
    }
}
