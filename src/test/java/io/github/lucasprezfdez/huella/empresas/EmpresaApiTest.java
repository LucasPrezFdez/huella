package io.github.lucasprezfdez.huella.empresas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.lucasprezfdez.huella.Datos;
import io.github.lucasprezfdez.huella.TestDeAplicacion;
import io.github.lucasprezfdez.huella.auditoria.Auditoria;
import io.github.lucasprezfdez.huella.comun.bd.EmpresaActiva;
import io.github.lucasprezfdez.huella.empresas.sesion.UsuarioEnSesion;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

@TestDeAplicacion
class EmpresaApiTest {

    private static final String DATOS = """
            {"razonSocial":"Nombre nuevo","domicilio":"Calle Mayor, 1","codigoPostal":"15001","municipio":"A Coruña","nif":"89890002E"}""";

    @Autowired MockMvc mvc;
    @Autowired Datos datos;
    @Autowired Auditoria auditoria;
    @Autowired TransactionTemplate tx;

    private Empresa empresa;
    private UsuarioEnSesion administrador;
    private String ruta;

    @BeforeEach
    void preparar() {
        empresa = datos.empresa();
        administrador = datos.usuario(empresa, Rol.ADMINISTRADOR);
        ruta = "/api/empresas/" + empresa.getId();
    }

    @Test
    void soloElAdministradorCambiaLosDatosFiscalesYQuedaAnotado() throws Exception {
        for (var rol : List.of(Rol.FACTURACION, Rol.CONSULTA)) {
            var otro = datos.usuario(empresa, rol);
            mvc.perform(get(ruta).with(user(otro))).andExpect(status().isOk());
            mvc.perform(con(put(ruta), otro, DATOS)).andExpect(status().isForbidden());
        }
        mvc.perform(con(put(ruta), administrador, DATOS)).andExpect(status().isOk())
                .andExpect(jsonPath("$.razonSocial").value("Nombre nuevo"))
                .andExpect(jsonPath("$.nif").value(empresa.getNif().valor())); // el NIF enviado se ignora
        mvc.perform(get(ruta + "/auditoria").with(user(administrador)))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elementos[0].usuario").value(administrador.getUsername()))
                .andExpect(jsonPath("$.elementos[0].detalle").value("razón social: «Empresa de prueba» → «Nombre nuevo»"));
    }

    @Test
    void losErroresDicenQueCampoFalla() throws Exception {
        mvc.perform(con(put(ruta), administrador, "{\"razonSocial\":\" \",\"codigoPostal\":\"1\"}")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.razonSocial").value("Escribe la razón social"))
                .andExpect(jsonPath("$.errores.codigoPostal").value("Son cinco cifras"));
    }

    @Test
    void elEventoYElCambioSeDeshacenJuntos() throws Exception {
        assertThatThrownBy(() -> EmpresaActiva.en(empresa.getId(), () -> tx.execute(t -> {
            auditoria.anotar("Prueba", "");
            throw new IllegalStateException("fallo provocado");
        }))).hasMessage("fallo provocado");
        mvc.perform(get(ruta + "/auditoria").with(user(administrador))).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void unUsuarioTieneUnRolDistintoEnCadaEmpresaYPerderloEsInmediato() throws Exception {
        var otra = datos.empresa();
        var persona = datos.usuario(empresa, Rol.CONSULTA);
        datos.dar(persona, otra, Rol.ADMINISTRADOR);
        mvc.perform(con(put("/api/empresas/" + otra.getId()), persona, DATOS)).andExpect(status().isOk());
        mvc.perform(con(put(ruta), persona, DATOS)).andExpect(status().isForbidden());

        mvc.perform(delete(ruta + "/usuarios/" + persona.id()).with(user(administrador)).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get(ruta).with(user(persona))).andExpect(status().isForbidden());
    }

    @Test
    void daAccesoAUnUsuarioExistenteUnaSolaVez() throws Exception {
        var persona = datos.usuario();
        String cuerpo = "{\"correo\":\"" + persona.getUsername() + "\",\"rol\":\"CONSULTA\"}";
        mvc.perform(con(post(ruta + "/usuarios"), administrador, cuerpo)).andExpect(status().isCreated());
        mvc.perform(con(post(ruta + "/usuarios"), administrador, cuerpo)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.correo").exists());
        mvc.perform(con(post(ruta + "/usuarios"), administrador, "{\"correo\":\"nadie@ejemplo.test\",\"rol\":\"CONSULTA\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void laEmpresaNuncaSeQuedaSinAdministradorNiConDosPeticionesALaVez() throws Exception {
        mvc.perform(delete(ruta + "/usuarios/" + administrador.id()).with(user(administrador)).with(csrf())).andExpect(status().isConflict());
        for (int i = 0; i < 10; i++) {
            var x = datos.empresa();
            var uno = datos.usuario(x, Rol.ADMINISTRADOR);
            var dos = datos.usuario(x, Rol.ADMINISTRADOR);
            var estados = List.of(renunciar(x, uno), renunciar(x, dos)).stream().map(CompletableFuture::join).sorted().toList();
            assertThat(estados).containsExactly(200, 409);
        }
    }

    private CompletableFuture<Integer> renunciar(Empresa x, UsuarioEnSesion quien) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return mvc.perform(con(put("/api/empresas/" + x.getId() + "/usuarios/" + quien.id()), quien, "{\"rol\":\"CONSULTA\"}"))
                        .andReturn().getResponse().getStatus();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }

    private static MockHttpServletRequestBuilder con(MockHttpServletRequestBuilder peticion, UsuarioEnSesion quien, String cuerpo) {
        return peticion.with(user(quien)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(cuerpo);
    }
}
