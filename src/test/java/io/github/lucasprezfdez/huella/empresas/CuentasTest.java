package io.github.lucasprezfdez.huella.empresas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import io.github.lucasprezfdez.huella.Api;
import io.github.lucasprezfdez.huella.Datos;
import io.github.lucasprezfdez.huella.TestDeAplicacion;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.web.servlet.MockMvc;

/** Altas de empresas y usuarios y cambio de contraseña (ADR-015). */
@TestDeAplicacion
@ExtendWith(OutputCaptureExtension.class)
class CuentasTest {

    private static final String NUEVA = "otra-clave-muy-larga";

    @Autowired MockMvc mvc;
    @Autowired Api api;
    @Autowired Datos datos;

    private static String empresa(String nif) {
        return """
                {"nif":"%s","razonSocial":"Taller nuevo","domicilio":"Calle Real, 2","codigoPostal":"15001","municipio":"A Coruña",
                 "actividadMinorista":false}""".formatted(nif);
    }

    private static String persona(String correo, String clave) {
        return "{\"nombre\":\"Persona nueva\",\"correo\":\"" + correo + "\",\"clave\":\"" + clave + "\",\"rol\":\"FACTURACION\"}";
    }

    private int entrar(String correo, String clave) throws Exception {
        return mvc.perform(post("/api/sesion").with(csrf()).param("correo", correo).param("clave", clave)).andReturn().getResponse().getStatus();
    }

    @Test
    void quienAdministraCreaOtraEmpresaListaParaFacturar() {
        var admin = datos.usuario(datos.empresa(), Rol.ADMINISTRADOR);
        var nif = Datos.nifNuevo().valor();
        var ruta = "/api/empresas/" + api.crear(admin, "/api/empresas", empresa(nif));
        assertThat(api.get(admin, ruta + "/series").<List<String>>leer("$[*].codigo")).containsExactly("F", "PRU", "R", "RS", "S");
        assertThat(api.get(admin, ruta + "/usuarios").<List<String>>leer("$[*].rol")).containsExactly("ADMINISTRADOR");
        assertThat(api.get(admin, ruta + "/auditoria").<List<String>>leer("$.elementos[*].accion")).containsExactly("Empresa creada");
        assertThat(api.post(admin, "/api/empresas", empresa(nif)).error("nif")).contains("Ya hay una empresa");
        assertThat(api.post(admin, "/api/empresas", empresa("no")).error("nif")).isNotBlank();
    }

    @Test
    void sinAdministrarNingunaNoSeCreanEmpresas() throws Exception {
        var facturacion = datos.usuario(datos.empresa(), Rol.FACTURACION);
        assertThat(api.post(facturacion, "/api/empresas", empresa(Datos.nifNuevo().valor())).estado()).isEqualTo(403);
        assertThat(api.post(datos.usuario(), "/api/empresas", empresa(Datos.nifNuevo().valor())).estado()).isEqualTo(403);
        assertThat(mvc.perform(post("/api/empresas").with(csrf())).andReturn().getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void elUsuarioCreadoEntraConSuContrasena(CapturedOutput log) throws Exception {
        var empresa = datos.empresa();
        var admin = datos.usuario(empresa, Rol.ADMINISTRADOR);
        String ruta = "/api/empresas/" + empresa.getId() + "/usuarios/nuevos";
        String correo = UUID.randomUUID() + "@ejemplo.test";
        assertThat(api.post(admin, ruta, persona(correo, "corta")).error("clave")).contains("10");
        assertThat(api.post(admin, ruta, persona(correo, "ñ".repeat(40))).error("clave")).contains("larga");
        assertThat(api.post(admin, ruta, persona("sin-arroba", NUEVA)).error("correo")).isNotBlank();
        assertThat(api.post(admin, ruta, persona(correo.toUpperCase(), NUEVA)).estado()).isEqualTo(201);
        assertThat(entrar(correo, NUEVA)).isEqualTo(204);
        assertThat(api.post(admin, ruta, persona(correo, NUEVA)).error("correo")).contains("Ya hay un usuario");
        assertThat(api.post(datos.usuario(empresa, Rol.FACTURACION), ruta, persona("x" + correo, NUEVA)).estado()).isEqualTo(403);
        assertThat(log.getAll()).doesNotContain(NUEVA);
    }

    @Test
    void cambiarLaContrasenaPideLaDeAhora() throws Exception {
        var usuario = datos.usuario();
        String cambio = "{\"actual\":\"%s\",\"nueva\":\"%s\"}";
        assertThat(api.put(usuario, "/api/sesion/clave", cambio.formatted("no-es-esta", NUEVA)).error("actual")).isNotBlank();
        assertThat(api.put(usuario, "/api/sesion/clave", cambio.formatted(Datos.CLAVE, "corta")).error("nueva")).isNotBlank();
        assertThat(api.put(usuario, "/api/sesion/clave", cambio.formatted(Datos.CLAVE, NUEVA)).estado()).isEqualTo(204);
        assertThat(entrar(usuario.getUsername(), Datos.CLAVE)).isEqualTo(401);
        assertThat(entrar(usuario.getUsername(), NUEVA)).isEqualTo(204);
    }

    @Test
    void probarContrasenasDesdeUnaSesionAbiertaTambienSeFrena() {
        var usuario = datos.usuario();
        String mala = "{\"actual\":\"no-es-esta\",\"nueva\":\"" + NUEVA + "\"}";
        for (int i = 0; i < 5; i++) {
            assertThat(api.put(usuario, "/api/sesion/clave", mala).estado()).isEqualTo(400);
        }
        assertThat(api.put(usuario, "/api/sesion/clave", mala.replace("no-es-esta", Datos.CLAVE)).estado()).isEqualTo(409);
    }
}
