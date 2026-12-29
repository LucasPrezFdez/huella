package io.github.lucasprezfdez.huella;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import io.github.lucasprezfdez.huella.empresas.Empresas;
import io.github.lucasprezfdez.huella.empresas.Rol;
import io.github.lucasprezfdez.huella.empresas.sesion.UsuarioEnSesion;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Aislamiento de todos los endpoints de empresa (ADR-004). Los recorre desde el registro de Spring: si se añade uno con un
 * identificador y no se dice aquí cómo probarlo, el test falla.
 */
@TestDeAplicacion
class AislamientoTest {

    private static final String PRODUCTO = "{\"nombre\":\"Algo\",\"precio\":\"1\",\"claseIva\":\"GENERAL\"}";

    /** Un identificador de la empresa B y un cuerpo válido para pedirlo bajo la ruta de A. Sin cuerpo aquí, lo pone {@link #cuerpo}. */
    private record Caso(Function<AislamientoTest, UUID> deB, String cuerpo) { }

    private static final Map<String, Caso> CASOS = Map.ofEntries(
            caso("PUT", "/usuarios/{usuarioId}", t -> t.deB.administrador.id(), "{\"rol\":\"CONSULTA\"}"),
            caso("DELETE", "/usuarios/{usuarioId}", t -> t.deB.administrador.id(), null),
            caso("GET", "/clientes/{clienteId}", t -> t.deB.cliente, null),
            caso("PUT", "/clientes/{clienteId}", t -> t.deB.cliente, Escenario.cliente("89890002E", "Cambiado")),
            caso("GET", "/productos/{productoId}", t -> t.productoDeB, null),
            caso("PUT", "/productos/{productoId}", t -> t.productoDeB, PRODUCTO),
            caso("GET", "/facturas/{facturaId}", t -> t.facturaDeB, null),
            caso("PUT", "/facturas/{facturaId}", t -> t.facturaDeB, null),
            caso("POST", "/facturas/{facturaId}/descartar", t -> t.facturaDeB, "{\"version\":0}"),
            caso("POST", "/facturas/{facturaId}/emitir", t -> t.facturaDeB, "{\"version\":0}"),
            caso("POST", "/facturas/{facturaId}/anular", t -> t.facturaDeB, null),
            caso("GET", "/facturas/{facturaId}/pdf", t -> t.facturaDeB, null),
            caso("GET", "/facturas/{facturaId}/cobros", t -> t.facturaDeB, null),
            caso("POST", "/facturas/{facturaId}/cobros", t -> t.facturaDeB, "{\"fecha\":\"2026-01-01\",\"importe\":\"1\",\"medio\":\"OTRO\"}"),
            caso("DELETE", "/facturas/{facturaId}/cobros/{cobroId}", t -> t.facturaDeB, null),
            caso("GET", "/registros/{registroId}/xml", t -> t.registroDeB, null),
            caso("POST", "/facturas/{facturaId}/rectificar", t -> t.facturaDeB, null));

    private static Map.Entry<String, Caso> caso(String metodo, String ruta, Function<AislamientoTest, UUID> deB, String cuerpo) {
        return Map.entry(metodo + " /api/empresas/{empresaId}" + ruta, new Caso(deB, cuerpo));
    }

    @Autowired MockMvc mvc;
    @Autowired Datos datos;
    @Autowired Api api;
    @Autowired Empresas empresas;
    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping rutas;

    private Escenario deA;
    private Escenario deB;
    private UsuarioEnSesion administradorDeA;
    private UUID productoDeB;
    private UUID facturaDeB;
    private UUID registroDeB;

    @BeforeEach
    void dosEmpresas() {
        deA = new Escenario(api, datos);
        deB = new Escenario(api, datos);
        administradorDeA = deA.administrador;
        productoDeB = api.crear(deB.administrador, deB.ruta + "/productos", PRODUCTO);
        deB.emitida(deB.completa("0", Escenario.linea("1", "10", "21")));
        registroDeB = UUID.fromString(api.get(deB.administrador, deB.ruta + "/registros").leer("$.elementos[0].id"));
        facturaDeB = deB.borrador(deB.completa("0", Escenario.linea("1", "10", "21")));
    }

    @Test
    void nadieEntraEnUnaEmpresaAjena() throws Exception {
        for (var e : endpoints()) {
            assertThat(estado(e, deB.empresa, UUID.randomUUID(), administradorDeA, null)).as(e).isEqualTo(403);
        }
    }

    @Test
    void sinSesionNoSeEntra() throws Exception {
        for (var e : endpoints()) {
            var peticion = request(HttpMethod.valueOf(e.split(" ")[0]), ruta(e, deA.empresa, UUID.randomUUID())).with(csrf());
            assertThat(mvc.perform(peticion).andReturn().getResponse().getStatus()).as(e).isEqualTo(401);
        }
    }

    @Test
    void consultaNoPuedeEscribir() throws Exception {
        var consulta = datos.usuario(empresas.getReferenceById(deA.empresa), Rol.CONSULTA);
        for (var e : endpoints()) {
            if (!e.startsWith("GET ")) {
                assertThat(estado(e, deA.empresa, UUID.randomUUID(), consulta, null)).as(e).isEqualTo(403);
            }
        }
    }

    @Test
    void unIdentificadorDeOtraEmpresaNoExiste() throws Exception {
        var conIdentificador = endpoints().stream().filter(e -> e.replace("{empresaId}", "").contains("{")).toList();
        assertThat(CASOS.keySet()).as("todos los endpoints con identificador tienen su caso")
                .containsExactlyInAnyOrderElementsOf(conIdentificador);
        for (var e : conIdentificador) {
            var caso = CASOS.get(e);
            assertThat(estado(e, deA.empresa, caso.deB().apply(this), administradorDeA, cuerpo(e, caso))).as(e).isEqualTo(404);
        }
        // Lo de B sigue como estaba.
        assertThat(deB.ver(facturaDeB).<String>leer("$.estado")).isEqualTo("BORRADOR");
        assertThat(api.get(deB.administrador, deB.ruta + "/usuarios").<List<String>>leer("$[*].rol")).containsExactly("ADMINISTRADOR");
    }

    /** Los cuerpos que necesitan datos de A: así, si la respuesta es 404, es por el identificador de B. */
    private String cuerpo(String endpoint, Caso caso) {
        if (endpoint.startsWith("PUT") && endpoint.endsWith("{facturaId}")) {
            return deA.completa("0", Escenario.linea("1", "10", "21"));
        }
        return endpoint.endsWith("/rectificar") ? deA.rectificativa("R1", deA.rectificativa) : caso.cuerpo();
    }

    private List<String> endpoints() {
        var todos = new TreeMap<String, Boolean>();
        rutas.getHandlerMethods().forEach((info, metodo) -> info.getPatternValues().stream()
                .filter(p -> p.startsWith("/api/empresas/")) // dar de alta una empresa no cuelga de ninguna: lo prueba CuentasTest
                .forEach(p -> info.getMethodsCondition().getMethods().forEach(m -> todos.put(m + " " + p, true))));
        assertThat(todos).isNotEmpty();
        return new ArrayList<>(todos.keySet());
    }

    private int estado(String endpoint, UUID empresa, UUID id, UsuarioEnSesion quien, String cuerpo) throws Exception {
        var peticion = request(HttpMethod.valueOf(endpoint.split(" ")[0]), ruta(endpoint, empresa, id)).with(user(quien)).with(csrf());
        if (cuerpo != null) {
            peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
        }
        return mvc.perform(peticion).andReturn().getResponse().getStatus();
    }

    private static String ruta(String endpoint, UUID empresa, UUID id) {
        return endpoint.split(" ")[1].replace("{empresaId}", empresa.toString()).replaceAll("\\{\\w+}", String.valueOf(id));
    }
}
