package io.github.lucasprezfdez.huella;

import java.util.Map;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Un solo contenedor para todos los tests de la aplicación. Cada test crea sus empresas, así que no se estorban. */
public class BaseCompartida implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    public static final PostgreSQLContainer POSTGRES = PostgresDePrueba.arrancar();

    @Override
    public void initialize(ConfigurableApplicationContext contexto) {
        contexto.getEnvironment().getPropertySources().addFirst(new MapPropertySource("postgres-de-prueba", Map.of(
                "spring.datasource.url", POSTGRES.getJdbcUrl(),
                "spring.datasource.username", "huella_app",
                "spring.datasource.password", PostgresDePrueba.CLAVE,
                "spring.flyway.url", POSTGRES.getJdbcUrl(),
                "spring.flyway.user", "huella_owner",
                "spring.flyway.password", PostgresDePrueba.CLAVE)));
    }
}
