package io.github.lucasprezfdez.huella.ejemplo;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.lucasprezfdez.huella.Api;
import io.github.lucasprezfdez.huella.Escenario;
import io.github.lucasprezfdez.huella.PostgresDePrueba;
import io.github.lucasprezfdez.huella.empresas.Empresas;
import io.github.lucasprezfdez.huella.empresas.Usuarios;
import io.github.lucasprezfdez.huella.empresas.sesion.UsuarioEnSesion;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Arranca como la demo: base de datos propia y vacía, y el perfil de ejemplo. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("ejemplo")
@Import(Api.class)
@DirtiesContext
class DatosDeEjemploTest {

    private static final PostgreSQLContainer POSTGRES = PostgresDePrueba.arrancar();

    @DynamicPropertySource
    static void conexion(DynamicPropertyRegistry registro) {
        PostgresDePrueba.conectar(POSTGRES, registro);
    }

    @Autowired Api api;
    @Autowired Empresas empresas;
    @Autowired Usuarios usuarios;
    @Autowired DatosDeEjemplo ejemplo;

    @Test
    void hayDosEmpresasConFacturasDeCadaTipoYLaCadenaEntera() {
        ejemplo.run(null); // la segunda vez no hace nada
        assertThat(empresas.count()).isEqualTo(2);
        var admin = sesion("admin@ejemplo.test");
        for (var empresa : empresas.findAll()) {
            String ruta = "/api/empresas/" + empresa.getId();
            var facturas = api.get(admin, ruta + "/facturas?size=50");
            assertThat(facturas.<List<String>>leer("$.elementos[*].tipo")).hasSize(10).contains("F1", "F2", "R1", "R5");
            assertThat(facturas.<List<String>>leer("$.elementos[*].estado")).contains("BORRADOR", "EMITIDA", "ANULADA");
            assertThat(api.get(admin, ruta + "/registros/verificacion").<Boolean>leer("$.correcta")).isTrue();
        }
    }

    @Test
    void enLaDemoNadieDejaFueraALosDemasNiEscribeUnCorreoReal() {
        var admin = sesion("admin@ejemplo.test");
        assertThat(api.put(admin, "/api/sesion/clave", "{\"actual\":\"prueba-huella\",\"nueva\":\"otra-contraseña\"}").estado()).isEqualTo(409);
        String ruta = "/api/empresas/" + empresas.findAll().getFirst().getId() + "/usuarios/nuevos";
        String nuevo = "{\"nombre\":\"Alguien\",\"correo\":\"%s\",\"clave\":\"una-clave-larga\",\"rol\":\"CONSULTA\"}";
        assertThat(api.post(admin, ruta, nuevo.formatted("alguien@otro.test")).error("correo")).contains("@ejemplo.test");
    }

    @Test
    void laDemoSoloAdmiteLosNifDeEjemplo() {
        String ruta = "/api/empresas/" + empresas.findAll().getFirst().getId() + "/clientes";
        String inventado = "0".repeat(8) + "T";
        assertThat(api.post(sesion("admin@ejemplo.test"), ruta, Escenario.cliente(inventado, "Alguien")).error("nif")).contains("NIF de ejemplo");
    }

    private UsuarioEnSesion sesion(String correo) {
        var u = usuarios.findByCorreo(correo).orElseThrow();
        return new UsuarioEnSesion(u.getId(), u.getCorreo(), u.getNombre(), u.getClave());
    }
}
