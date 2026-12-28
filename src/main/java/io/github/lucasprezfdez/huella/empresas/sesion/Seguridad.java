package io.github.lucasprezfdez.huella.empresas.sesion;

import io.github.lucasprezfdez.huella.empresas.Usuario;
import io.github.lucasprezfdez.huella.empresas.Usuarios;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

@Configuration(proxyBeanMethods = false)
class Seguridad {

    static final String ENTRAR = "/api/sesion";
    static final String SALIR = "/api/sesion/cerrar";

    /** Angular pone los estilos de cada componente en la página, y por eso los admite. Los scripts, solo los propios. */
    private static final String POLITICA = "default-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; "
            + "object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'none'";

    private static final Logger LOG = LoggerFactory.getLogger(Seguridad.class);

    private final JsonMapper json;

    Seguridad(JsonMapper json) {
        this.json = json;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService usuariosDeLaBaseDeDatos(Usuarios usuarios) {
        return correo -> usuarios.findByCorreo(Usuario.normalizar(correo))
                .map(u -> new UsuarioEnSesion(u.getId(), u.getCorreo(), u.getNombre(), u.getClave()))
                .orElseThrow(() -> new UsernameNotFoundException("No existe"));
    }

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, LimiteDeIntentos limite) {
        return http
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.POST, ENTRAR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/acerca").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .requestMatchers("/actuator/health/**").permitAll()
                        .requestMatchers("/actuator/**").denyAll()
                        .anyRequest().permitAll())
                .csrf(c -> c.spa())
                .headers(h -> h
                        .contentSecurityPolicy(c -> c.policyDirectives(POLITICA))
                        .referrerPolicy(r -> r.policy(ReferrerPolicy.SAME_ORIGIN)))
                .formLogin(f -> f
                        .loginProcessingUrl(ENTRAR).usernameParameter("correo").passwordParameter("clave")
                        .successHandler((peticion, respuesta, sesion) -> {
                            limite.acierto(origen(peticion));
                            respuesta.setStatus(HttpStatus.NO_CONTENT.value());
                        })
                        // El mismo mensaje si el usuario no existe que si la contraseña está mal.
                        .failureHandler((peticion, respuesta, error) -> {
                            if (error instanceof InternalAuthenticationServiceException) {
                                LOG.error("No se ha podido comprobar quién entra", error);
                                limite.devolver(origen(peticion));
                                responder(respuesta, HttpStatus.SERVICE_UNAVAILABLE, "Ahora mismo no se puede entrar. Prueba dentro de un momento.");
                                return;
                            }
                            responder(respuesta, HttpStatus.UNAUTHORIZED, "El correo o la contraseña no son correctos.");
                        }))
                .logout(l -> l.logoutUrl(SALIR)
                        .logoutSuccessHandler((peticion, respuesta, sesion) -> respuesta.setStatus(HttpStatus.NO_CONTENT.value())))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((peticion, respuesta, error) ->
                                responder(respuesta, HttpStatus.UNAUTHORIZED, "Tu sesión ha terminado. Vuelve a entrar."))
                        .accessDeniedHandler((peticion, respuesta, error) ->
                                responder(respuesta, HttpStatus.FORBIDDEN, "No tienes permiso para hacer esto.")))
                .addFilterBefore(new Freno(limite), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    private static String origen(HttpServletRequest peticion) {
        String correo = peticion.getParameter("correo");
        return peticion.getRemoteAddr() + " " + (correo == null ? "" : Usuario.normalizar(correo));
    }

    private void responder(HttpServletResponse respuesta, HttpStatus estado, String detalle) throws IOException {
        respuesta.setStatus(estado.value());
        respuesta.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        respuesta.setCharacterEncoding(StandardCharsets.UTF_8.name());
        respuesta.getWriter().write(json.writeValueAsString(ProblemDetail.forStatusAndDetail(estado, detalle)));
    }

    private final class Freno extends OncePerRequestFilter {

        private final RequestMatcher inicioDeSesion = PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, ENTRAR);
        private final LimiteDeIntentos limite;

        Freno(LimiteDeIntentos limite) {
            this.limite = limite;
        }

        @Override
        protected boolean shouldNotFilter(HttpServletRequest peticion) {
            return !inicioDeSesion.matches(peticion);
        }

        @Override
        protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
                throws ServletException, IOException {
            if (limite.intentar(origen(peticion))) {
                cadena.doFilter(peticion, respuesta);
            } else {
                responder(respuesta, HttpStatus.TOO_MANY_REQUESTS, "Demasiados intentos. Espera un minuto y vuelve a probar.");
            }
        }
    }
}
