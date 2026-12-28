package io.github.lucasprezfdez.huella;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.jayway.jsonpath.JsonPath;
import io.github.lucasprezfdez.huella.empresas.sesion.UsuarioEnSesion;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import java.util.List;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

/** Llama a la API como lo haría la interfaz. */
@TestComponent
public class Api {

    public record Respuesta(int estado, String cuerpo) {

        public <T> T leer(String ruta) {
            return JsonPath.read(cuerpo, ruta);
        }

        /** El motivo del error de un campo. */
        public String error(String campo) {
            return JsonPath.read(cuerpo, "$.errores['" + campo + "']");
        }
    }

    private final MockMvc mvc;

    Api(MockMvc mvc) {
        this.mvc = mvc;
    }

    public Respuesta get(UsuarioEnSesion quien, String ruta) {
        return pedir(quien, HttpMethod.GET, ruta, null);
    }

    /** Para lo que no es texto. */
    public byte[] descargar(UsuarioEnSesion quien, String ruta) {
        try {
            var respuesta = mvc.perform(request(HttpMethod.GET, ruta).with(user(quien))).andReturn().getResponse();
            if (respuesta.getStatus() != 200) {
                throw new AssertionError(ruta + " → " + respuesta.getStatus());
            }
            return respuesta.getContentAsByteArray();
        } catch (Exception e) {
            throw new IllegalStateException(ruta, e);
        }
    }

    public Respuesta post(UsuarioEnSesion quien, String ruta, String cuerpo) {
        return pedir(quien, HttpMethod.POST, ruta, cuerpo);
    }

    public Respuesta put(UsuarioEnSesion quien, String ruta, String cuerpo) {
        return pedir(quien, HttpMethod.PUT, ruta, cuerpo);
    }

    public Respuesta quitar(UsuarioEnSesion quien, String ruta) {
        return pedir(quien, HttpMethod.DELETE, ruta, null);
    }

    /** Crea algo y devuelve su identificador. */
    public UUID crear(UsuarioEnSesion quien, String ruta, String cuerpo) {
        var respuesta = post(quien, ruta, cuerpo);
        if (respuesta.estado() != 201) {
            throw new AssertionError(ruta + " → " + respuesta);
        }
        return UUID.fromString(respuesta.leer("$.id"));
    }

    /** La misma petición varias veces a la vez. Devuelve los estados en orden. */
    public List<Integer> aLaVez(int veces, UsuarioEnSesion quien, String ruta, String cuerpo) {
        var todas = IntStream.range(0, veces).mapToObj(i -> CompletableFuture.supplyAsync(() -> post(quien, ruta, cuerpo).estado())).toList();
        return todas.stream().map(CompletableFuture::join).sorted().toList();
    }

    private Respuesta pedir(UsuarioEnSesion quien, HttpMethod metodo, String ruta, String cuerpo) {
        try {
            var peticion = request(metodo, ruta).with(user(quien)).with(csrf());
            if (cuerpo != null) {
                peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
            }
            MockHttpServletResponse respuesta = mvc.perform(peticion).andReturn().getResponse();
            return new Respuesta(respuesta.getStatus(), respuesta.getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException(ruta, e);
        }
    }
}
