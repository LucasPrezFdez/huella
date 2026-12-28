package io.github.lucasprezfdez.huella.comun.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.lucasprezfdez.huella.Datos;
import io.github.lucasprezfdez.huella.TestDeAplicacion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

@TestDeAplicacion
class InterfazTest {

    @Autowired MockMvc mvc;
    @Autowired Datos datos;

    @Test
    void lasRutasDeLaInterfazRespondenConLaPagina() throws Exception {
        for (var ruta : new String[] {"/entrar", "/e/123/facturas/456/editar"}) {
            mvc.perform(get(ruta)).andExpect(status().isOk()).andExpect(content().string(containsString("interfaz de prueba")))
                    .andExpect(header().string("Cache-Control", "no-cache"))
                    .andExpect(header().string("Content-Security-Policy", containsString("default-src 'self'")));
        }
        mvc.perform(get("/prueba-ABC123.js")).andExpect(status().isOk()).andExpect(header().string("Cache-Control", containsString("immutable")));
    }

    @Test
    void loQueNoExisteEsUn404YNoLaPagina() throws Exception {
        mvc.perform(get("/no-existe.js")).andExpect(status().isNotFound());
        mvc.perform(get("/api/no-existe").with(user(datos.usuario()))).andExpect(status().isNotFound());
    }

    @Test
    void acercaSeVeSinEntrarPeroSinElProductor() throws Exception {
        mvc.perform(get("/api/acerca")).andExpect(status().isOk())
                .andExpect(jsonPath("$.sistema").value("huella")).andExpect(jsonPath("$.demo").value(false))
                .andExpect(jsonPath("$.productor").isEmpty());
        mvc.perform(get("/api/acerca").with(user(datos.usuario())))
                .andExpect(jsonPath("$.productor.nombre").value("CERTIFICADO UNO TELEMATICAS"));
    }
}
