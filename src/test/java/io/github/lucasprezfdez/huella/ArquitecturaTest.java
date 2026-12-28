package io.github.lucasprezfdez.huella;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.modulith.core.ApplicationModules;

class ArquitecturaTest {

    private static final String BASE = "io.github.lucasprezfdez.huella";

    /** ADR-003: SQL a mano solo en la numeración, la cadena, los registros y el componente que fija la empresa. */
    private static final ArchRule JDBC_SOLO_DONDE_TOCA = noClasses()
            .that().resideOutsideOfPackages(BASE + ".facturacion.emision..", BASE + ".registro..", BASE + ".comun.bd..")
            .should().dependOnClassesThat().areAssignableTo(JdbcClient.class)
            .allowEmptyShould(true);

    @Test
    void losModulosRespetanSusLimites() {
        var modulos = ApplicationModules.of(HuellaApplication.class);
        assertThat(modulos.stream().map(m -> m.getIdentifier().toString()))
                .contains("empresas", "catalogo", "facturacion", "auditoria", "comun");
        modulos.verify();
    }

    @Test
    void jdbcClientSoloApareceDondeLoPermiteElAdr003() {
        JavaClasses clases = new ClassFileImporter().withImportOption(new ImportOption.DoNotIncludeTests()).importPackages(BASE);
        JDBC_SOLO_DONDE_TOCA.check(clases);
    }

    /** Control: el prototipo usa JdbcClient fuera de los paquetes permitidos, así que la regla tiene que saltar. */
    @Test
    void laReglaDetectaUnUsoProhibido() {
        JavaClasses prototipo = new ClassFileImporter().importPackages("io.github.lucasprezfdez.prototipo");
        assertThatThrownBy(() -> JDBC_SOLO_DONDE_TOCA.check(prototipo)).isInstanceOf(AssertionError.class)
                .hasMessageContaining("EmisorJdbc");
    }
}
