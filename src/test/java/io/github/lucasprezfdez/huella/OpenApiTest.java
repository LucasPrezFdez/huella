package io.github.lucasprezfdez.huella;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

@TestDeAplicacion
class OpenApiTest {

    @Autowired MockMvc mvc;

    /** Si falla porque has cambiado la API, copia {@code target/openapi.json} encima y revisa la diferencia en el PR. */
    @Test
    void laCopiaDelRepositorioEsLaDelCodigo() throws Exception {
        var respuesta = mvc.perform(get("/openapi")).andReturn().getResponse();
        assertThat(respuesta.getStatus()).isEqualTo(200);
        String generada = respuesta.getContentAsString(StandardCharsets.UTF_8).replace("\r\n", "\n").strip() + "\n";
        Files.writeString(Path.of("target/openapi.json"), generada);
        assertThat(Path.of("docs/openapi.json")).content(StandardCharsets.UTF_8).isEqualToNormalizingNewlines(generada);
    }
}
