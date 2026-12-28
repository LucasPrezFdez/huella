package io.github.lucasprezfdez.huella.empresas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.lucasprezfdez.huella.Datos;
import io.github.lucasprezfdez.huella.TestDeAplicacion;
import java.util.Collections;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@TestDeAplicacion
@ExtendWith(OutputCaptureExtension.class)
class SesionTest {

    @Autowired MockMvc mvc;
    @Autowired Datos datos;
    @Autowired Usuarios usuarios;

    @Test
    void entrarVerLasEmpresasYSalir(CapturedOutput log) throws Exception {
        var empresa = datos.empresa();
        var usuario = datos.usuario(empresa, Rol.FACTURACION);
        var antes = new MockHttpSession();
        String idAntes = antes.getId();

        var sesion = (MockHttpSession) mvc.perform(post("/api/sesion").session(antes).with(csrf())
                        .with(peticion -> {
                            peticion.setRequestedSessionId(idAntes); // el navegador manda su cookie
                            return peticion;
                        })
                        .param("correo", usuario.getUsername().toUpperCase()).param("clave", Datos.CLAVE))
                .andExpect(status().isNoContent()).andReturn().getRequest().getSession();
        assertThat(sesion.getId()).as("la sesión cambia de identificador al entrar").isNotEqualTo(idAntes);

        mvc.perform(get("/api/sesion").session(sesion)).andExpect(status().isOk())
                .andExpect(jsonPath("$.empresas[0].id").value(empresa.getId().toString()))
                .andExpect(jsonPath("$.empresas[0].rol").value("FACTURACION"))
                .andExpect(jsonPath("$.clave").doesNotExist());

        mvc.perform(post("/api/sesion/cerrar").session(sesion).with(csrf())).andExpect(status().isNoContent());
        assertThat(sesion.isInvalid()).isTrue();
        assertThat(log.getAll()).doesNotContain(Datos.CLAVE);
    }

    @Test
    void laClaveSeGuardaCifrada() {
        var usuario = datos.usuario();
        assertThat(usuarios.findById(usuario.id()).orElseThrow().getClave()).startsWith("{bcrypt}").doesNotContain(Datos.CLAVE);
    }

    @Test
    void unUsuarioQueNoExisteYUnaClaveMalaDanLaMismaRespuesta() throws Exception {
        var claveMala = entrar(datos.usuario().getUsername(), "otra").andExpect(status().isUnauthorized()).andReturn().getResponse();
        var noExiste = entrar("nadie@ejemplo.test", "otra").andExpect(status().isUnauthorized()).andReturn().getResponse();
        assertThat(noExiste.getContentAsString()).isEqualTo(claveMala.getContentAsString()).isNotBlank();
        assertThat(noExiste.getContentType()).isEqualTo(claveMala.getContentType()).startsWith("application/problem+json");
    }

    @Test
    void variosFallosSeguidosFrenanLosSiguientes() throws Exception {
        String correo = datos.usuario().getUsername();
        for (int i = 0; i < 5; i++) {
            entrar(correo, "otra").andExpect(status().isUnauthorized());
        }
        entrar(correo, Datos.CLAVE).andExpect(status().isTooManyRequests());
        entrar(datos.usuario().getUsername(), Datos.CLAVE).andExpect(status().isNoContent()); // a otro usuario no le afecta
    }

    @Test
    void muchosIntentosALaVezNoSeSaltanElLimite() throws Exception {
        String correo = datos.usuario().getUsername();
        try (var hilos = Executors.newFixedThreadPool(20)) {
            var estados = hilos.invokeAll(Collections.<Callable<Integer>>nCopies(20, () -> entrar(correo, "otra").andReturn().getResponse().getStatus()));
            int comprobados = 0;
            for (var estado : estados) {
                comprobados += estado.get() == 401 ? 1 : 0;
            }
            assertThat(comprobados).isEqualTo(5);
        }
    }

    @Test
    void siFallaLaBaseDeDatosNoDiceQueLaClaveEstaMalNiCuentaElIntento() throws Exception {
        for (int i = 0; i < 6; i++) {
            entrar("nulo\0@ejemplo.test", "otra").andExpect(status().isServiceUnavailable()); // PostgreSQL no admite ese carácter
        }
    }

    @Test
    void sinTokenCsrfNoSeEscribe() throws Exception {
        mvc.perform(post("/api/sesion").param("correo", "a").param("clave", "b")).andExpect(status().isForbidden());
    }

    private ResultActions entrar(String correo, String clave) throws Exception {
        return mvc.perform(post("/api/sesion").with(csrf()).param("correo", correo).param("clave", clave));
    }
}
