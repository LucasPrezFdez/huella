package io.github.lucasprezfdez.huella.empresas.sesion;

import io.github.lucasprezfdez.huella.comun.web.DatoNoValido;
import io.github.lucasprezfdez.huella.comun.web.OperacionNoPermitida;
import io.github.lucasprezfdez.huella.empresas.Empresas;
import io.github.lucasprezfdez.huella.empresas.Pertenencias;
import io.github.lucasprezfdez.huella.empresas.ReglasDeCuentas;
import io.github.lucasprezfdez.huella.empresas.Rol;
import io.github.lucasprezfdez.huella.empresas.Usuarios;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SesionApi {

    record EmpresaConRol(UUID id, String razonSocial, String nif, Rol rol) { }

    /** {@code variasEmpresas}: la instalación lleva más de una, y la aplicación tiene que decirlo (art. 2.d de la orden). */
    record SesionVista(String nombre, String correo, boolean variasEmpresas, List<EmpresaConRol> empresas) { }

    record CambioDeClave(@NotBlank(message = "Escribe la contraseña de ahora") String actual, @NotBlank(message = "Escribe la nueva") String nueva) {

        @Override
        public String toString() {
            return "CambioDeClave[]"; // las contraseñas no salen en ningún log
        }
    }

    private static final Logger LOG = LoggerFactory.getLogger(SesionApi.class);

    private final Pertenencias pertenencias;
    private final Empresas empresas;
    private final Usuarios usuarios;
    private final PasswordEncoder cifrador;
    private final ReglasDeCuentas reglas;
    private final LimiteDeIntentos limite;

    SesionApi(Pertenencias pertenencias, Empresas empresas, Usuarios usuarios, PasswordEncoder cifrador, ReglasDeCuentas reglas,
            LimiteDeIntentos limite) {
        this.pertenencias = pertenencias;
        this.empresas = empresas;
        this.usuarios = usuarios;
        this.cifrador = cifrador;
        this.reglas = reglas;
        this.limite = limite;
    }

    @GetMapping(Seguridad.ENTRAR)
    @Transactional(readOnly = true)
    public SesionVista ver(@AuthenticationPrincipal UsuarioEnSesion usuario) {
        var suyas = pertenencias.deUsuario(usuario.id()).stream().map(p -> new EmpresaConRol(p.getEmpresa().getId(),
                p.getEmpresa().getRazonSocial(), p.getEmpresa().getNif().valor(), p.getRol())).toList();
        return new SesionVista(usuario.nombre(), usuario.getUsername(), empresas.count() > 1, suyas);
    }

    /** Pide la de ahora: quien encuentre la sesión abierta no puede quedarse con la cuenta. Los fallos se frenan como al entrar. */
    @PutMapping(Seguridad.ENTRAR + "/clave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void cambiarClave(@AuthenticationPrincipal UsuarioEnSesion quien, @Valid @RequestBody CambioDeClave cambio, HttpServletRequest peticion) {
        reglas.exigirQueNoSeaCompartido(quien.getUsername());
        reglas.comprobarClave("nueva", cambio.nueva());
        String intento = "clave " + quien.id();
        if (!limite.intentar(intento)) {
            throw new OperacionNoPermitida("Demasiados intentos. Espera un minuto y vuelve a probar.");
        }
        if (!cifrador.matches(cambio.actual(), usuarios.findById(quien.id()).orElseThrow().getClave())) {
            throw new DatoNoValido("actual", "No es tu contraseña de ahora");
        }
        limite.acierto(intento);
        usuarios.cambiarClave(quien.id(), cifrador.encode(cambio.nueva()));
        peticion.getSession();
        peticion.changeSessionId();
        LOG.info("Contraseña cambiada: usuario {}", quien.id());
    }
}
