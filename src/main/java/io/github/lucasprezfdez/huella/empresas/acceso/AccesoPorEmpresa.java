package io.github.lucasprezfdez.huella.empresas.acceso;

import io.github.lucasprezfdez.huella.comun.bd.EmpresaActiva;
import io.github.lucasprezfdez.huella.comun.web.SoloAdministrador;
import io.github.lucasprezfdez.huella.empresas.Pertenencias;
import io.github.lucasprezfdez.huella.empresas.Rol;
import io.github.lucasprezfdez.huella.empresas.sesion.UsuarioEnSesion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Puerta de todo lo que cuelga de {@code /api/empresas/{empresaId}}: comprueba que el usuario pertenece a la empresa y
 * que su rol basta, y fija la empresa activa. La RLS es la segunda barrera (ADR-004).
 */
@Configuration(proxyBeanMethods = false)
class AccesoPorEmpresa implements WebMvcConfigurer, HandlerInterceptor {

    private static final Set<String> LECTURA = Set.of("GET", "HEAD", "OPTIONS");

    private final Pertenencias pertenencias;

    AccesoPorEmpresa(Pertenencias pertenencias) {
        this.pertenencias = pertenencias;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registro) {
        registro.addInterceptor(this).addPathPatterns("/api/empresas/**").excludePathPatterns(EmpresasApi.RUTA);
    }

    @Override
    public boolean preHandle(HttpServletRequest peticion, HttpServletResponse respuesta, Object destino) {
        if (!(destino instanceof HandlerMethod metodo)) {
            return true;
        }
        var empresa = empresaDeLaRuta(peticion);
        var usuario = (UsuarioEnSesion) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        Rol rol = pertenencias.rolDe(usuario.id(), empresa).orElseThrow(() -> new AccessDeniedException("No pertenece a la empresa"));
        boolean soloLee = LECTURA.contains(peticion.getMethod());
        boolean basta = metodo.hasMethodAnnotation(SoloAdministrador.class) ? rol == Rol.ADMINISTRADOR : soloLee || rol != Rol.CONSULTA;
        if (!basta) {
            throw new AccessDeniedException("El rol no basta");
        }
        EmpresaActiva.fijar(empresa);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest peticion, HttpServletResponse respuesta, Object destino, Exception error) {
        EmpresaActiva.quitar();
    }

    @SuppressWarnings("unchecked")
    private static UUID empresaDeLaRuta(HttpServletRequest peticion) {
        var variables = (Map<String, String>) peticion.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        try {
            return UUID.fromString(variables.get("empresaId"));
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new AccessDeniedException("La ruta no lleva una empresa");
        }
    }
}
