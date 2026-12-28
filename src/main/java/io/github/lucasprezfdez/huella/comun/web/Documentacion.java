package io.github.lucasprezfdez.huella.comun.web;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** La especificación OpenAPI sale del código. La copia de {@code docs/openapi.json} la compara un test. */
@Configuration(proxyBeanMethods = false)
class Documentacion {

    @Bean
    OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info().title("huella").version("1").description("""
                        API de huella, un proyecto de demostración de facturación. No envía registros a la AEAT.

                        Los importes van como texto con dos decimales. La sesión se abre con `POST /api/sesion` (formulario con `correo` y \
                        `clave`), y las escrituras llevan la cabecera `X-XSRF-TOKEN` con el valor de la cookie `XSRF-TOKEN`. Los errores \
                        son `application/problem+json`; los de validación llevan `errores: {campo: motivo}`."""))
                .servers(List.of(new Server().url("/")));
    }

    /** Nombres estables: sin esto, dos métodos que se llaman igual reciben un sufijo que depende del orden de carga. */
    @Bean
    OperationCustomizer nombres() {
        return (operacion, metodo) -> {
            String grupo = metodo.getBeanType().getSimpleName().replaceAll("(Api|\\$.*)$", "");
            String nombre = metodo.getMethod().getName();
            return operacion.operationId(nombre + Character.toUpperCase(grupo.charAt(0)) + grupo.substring(1)).tags(List.of(grupo));
        };
    }
}
