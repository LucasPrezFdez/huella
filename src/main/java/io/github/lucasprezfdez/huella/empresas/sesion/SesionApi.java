package io.github.lucasprezfdez.huella.empresas.sesion;

import io.github.lucasprezfdez.huella.empresas.Empresas;
import io.github.lucasprezfdez.huella.empresas.Pertenencias;
import io.github.lucasprezfdez.huella.empresas.Rol;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SesionApi {

    record EmpresaConRol(UUID id, String razonSocial, String nif, Rol rol) { }

    /** {@code variasEmpresas}: la instalación lleva más de una, y la aplicación tiene que decirlo (art. 2.d de la orden). */
    record SesionVista(String nombre, String correo, boolean variasEmpresas, List<EmpresaConRol> empresas) { }

    private final Pertenencias pertenencias;
    private final Empresas empresas;

    SesionApi(Pertenencias pertenencias, Empresas empresas) {
        this.pertenencias = pertenencias;
        this.empresas = empresas;
    }

    @GetMapping(Seguridad.ENTRAR)
    @Transactional(readOnly = true)
    public SesionVista ver(@AuthenticationPrincipal UsuarioEnSesion usuario) {
        var suyas = pertenencias.deUsuario(usuario.id()).stream().map(p -> new EmpresaConRol(p.getEmpresa().getId(),
                p.getEmpresa().getRazonSocial(), p.getEmpresa().getNif().valor(), p.getRol())).toList();
        return new SesionVista(usuario.nombre(), usuario.getUsername(), empresas.count() > 1, suyas);
    }
}
