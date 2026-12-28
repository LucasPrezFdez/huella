package io.github.lucasprezfdez.huella;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

/**
 * PostgreSQL real, uno para todos los tests. La aplicación conecta como {@code huella_app}, nunca con el usuario del
 * contenedor: es superusuario y se saltaría la RLS (ADR-004).
 */
public abstract class PostgresDePrueba {

    private static final String CLAVE = "solo-para-tests";

    protected static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:19"))
            .withDatabaseName("huella")
            .withEnv("HUELLA_OWNER_PASSWORD", CLAVE)
            .withEnv("HUELLA_APP_PASSWORD", CLAVE)
            .withCopyFileToContainer(MountableFile.forHostPath("docker/postgres/01-roles.sh"),
                    "/docker-entrypoint-initdb.d/01-roles.sh")
            .withCommand("postgres", "-c", "log_statement=all");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void conexion(DynamicPropertyRegistry registro) {
        registro.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registro.add("spring.datasource.username", () -> "huella_app");
        registro.add("spring.datasource.password", () -> CLAVE);
        registro.add("spring.flyway.url", POSTGRES::getJdbcUrl);
        registro.add("spring.flyway.user", () -> "huella_owner");
        registro.add("spring.flyway.password", () -> CLAVE);
    }
}
