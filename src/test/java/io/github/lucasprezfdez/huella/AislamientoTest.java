package io.github.lucasprezfdez.huella;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import io.github.lucasprezfdez.huella.empresas.Empresa;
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

    /** Un identificador de la empresa B y un cuerpo válido para pedirlo bajo la ruta de A. */
    private record Caso(Function<AislamientoTest, UUID> deB, String cuerpo) { }

    private static final Map<String, Caso> CASOS = Map.of(
            "PUT /api/empresas/{empresaId}/usuarios/{usuarioId}", new Caso(t -> t.usuarioDeB.id(), "{\"rol\":\"CONSULTA\"}"),
            "DELETE /api/empresas/{empresaId}/usuarios/{usuarioId}", new Caso(t -> t.usuarioDeB.id(), null));

    @Autowired MockMvc mvc;
    @Autowired Datos datos;
    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping rutas;

    private Empresa a;
    private Empresa b;
    private UsuarioEnSesion administradorDeA;
    private UsuarioEnSesion usuarioDeB;

    @BeforeEach
    void dosEmpresas() {
        a = datos.empresa();
        b = datos.empresa();
        administradorDeA = datos.usuario(a, Rol.ADMINISTRADOR);
        usuarioDeB = datos.usuario(b, Rol.ADMINISTRADOR);
    }

    @Test
    void nadieEntraEnUnaEmpresaAjena() throws Exception {
        for (var e : endpoints()) {
            assertThat(estado(e, b.getId(), UUID.randomUUID(), administradorDeA, null)).as(e).isEqualTo(403);
        }
    }

    @Test
    void sinSesionNoSeEntra() throws Exception {
        for (var e : endpoints()) {
            var peticion = request(HttpMethod.valueOf(e.split(" ")[0]), ruta(e, a.getId(), UUID.randomUUID())).with(csrf());
            assertThat(mvc.perform(peticion).andReturn().getResponse().getStatus()).as(e).isEqualTo(401);
        }
    }

    @Test
    void consultaNoPuedeEscribir() throws Exception {
        var consulta = datos.usuario(a, Rol.CONSULTA);
        for (var e : endpoints()) {
            if (!e.startsWith("GET ")) {
                assertThat(estado(e, a.getId(), UUID.randomUUID(), consulta, null)).as(e).isEqualTo(403);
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
            assertThat(estado(e, a.getId(), caso.deB().apply(this), administradorDeA, caso.cuerpo())).as(e).isEqualTo(404);
        }
        // Lo de B sigue como estaba.
        assertThat(estado("GET /api/empresas/{empresaId}/usuarios", b.getId(), null, usuarioDeB, null)).isEqualTo(200);
    }

    private List<String> endpoints() {
        var todos = new TreeMap<String, Boolean>();
        rutas.getHandlerMethods().forEach((info, metodo) -> info.getPatternValues().stream()
                .filter(p -> p.startsWith("/api/empresas"))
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
