package io.github.lucasprezfdez.huella;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

/**
 * PostgreSQL real con los dos roles del ADR-004. La aplicación conecta como {@code huella_app}, nunca con el usuario del
 * contenedor: es superusuario y se saltaría la RLS.
 */
public final class PostgresDePrueba {

    public static final String CLAVE = "solo-para-tests";

    private PostgresDePrueba() {
    }

    public static PostgreSQLContainer arrancar() {
        var postgres = new PostgreSQLContainer(DockerImageName.parse("postgres:19"))
                .withDatabaseName("huella")
                .withEnv("HUELLA_OWNER_PASSWORD", CLAVE)
                .withEnv("HUELLA_APP_PASSWORD", CLAVE)
                .withCopyFileToContainer(MountableFile.forHostPath("docker/postgres/01-roles.sh"),
                        "/docker-entrypoint-initdb.d/01-roles.sh")
                .withCommand("postgres", "-c", "log_statement=all");
        postgres.start();
        return postgres;
    }

    public static void conectar(PostgreSQLContainer postgres, DynamicPropertyRegistry registro) {
        registro.add("spring.datasource.url", postgres::getJdbcUrl);
        registro.add("spring.datasource.username", () -> "huella_app");
        registro.add("spring.datasource.password", () -> CLAVE);
        registro.add("spring.flyway.url", postgres::getJdbcUrl);
        registro.add("spring.flyway.user", () -> "huella_owner");
        registro.add("spring.flyway.password", () -> CLAVE);
    }
}
