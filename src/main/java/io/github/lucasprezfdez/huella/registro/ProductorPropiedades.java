package io.github.lucasprezfdez.huella.registro;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Los textos tal como llegan. Se validan aparte para que un error no enseñe el valor en el log. */
@ConfigurationProperties("huella.productor")
record ProductorPropiedades(String nombreRazon, String nif, IdOtro idOtro) {

    record IdOtro(String codigoPais, String idType, String id) { }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(ProductorPropiedades.class)
    static class Configuracion {

        @Bean
        Productor productor(ProductorPropiedades propiedades) {
            return Productor.de(propiedades);
        }
    }
}
