package io.github.lucasprezfdez.huella.comun.web;

import java.io.IOException;
import java.time.Duration;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/** Sirve la aplicación Angular, que la imagen de Docker deja en {@code static/}. */
@Configuration(proxyBeanMethods = false)
class Interfaz implements WebMvcConfigurer {

    private static final String CARPETA = "classpath:/static/";

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registro) {
        // El nombre de estos ficheros cambia con su contenido.
        registro.addResourceHandler("/*.js", "/*.css").addResourceLocations(CARPETA)
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).immutable());
        registro.addResourceHandler("/**").addResourceLocations(CARPETA)
                .setCacheControl(CacheControl.noCache()).resourceChain(false).addResolver(new RutasDeAngular());
    }

    /** Las rutas de la interfaz no son ficheros: responden con {@code index.html}, y Angular enseña la pantalla. */
    private static final class RutasDeAngular extends PathResourceResolver {

        @Override
        protected Resource getResource(String ruta, Resource carpeta) throws IOException {
            var fichero = super.getResource(ruta, carpeta);
            boolean delServidor = ruta.contains(".") || ruta.startsWith("api/") || ruta.startsWith("actuator");
            return fichero != null || delServidor ? fichero : super.getResource("index.html", carpeta);
        }
    }
}
