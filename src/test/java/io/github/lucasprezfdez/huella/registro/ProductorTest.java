package io.github.lucasprezfdez.huella.registro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.lucasprezfdez.huella.registro.ProductorPropiedades.IdOtro;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class ProductorTest {

    private static final String NIF = "89890001K";

    @Test
    void admiteNifOIdOtroYNoEnsenaElNif() {
        var productor = Productor.de(new ProductorPropiedades("Uno", NIF, null));
        assertThat(productor.nif().valor()).isEqualTo(NIF);
        assertThat(productor.toString()).doesNotContain(NIF);
        assertThat(Productor.de(new ProductorPropiedades("Uno", null, new IdOtro("PT", "02", "X1"))).idOtro().id()).isEqualTo("X1");
        assertThat(Productor.de(new ProductorPropiedades("Uno", null, new IdOtro(" PT", "02 ", " X1 "))).idOtro())
                .as("sin los espacios que se cuelan en la configuración").isEqualTo(new Productor.IdOtro("PT", "02", "X1"));
    }

    @ParameterizedTest
    @MethodSource
    void siNoEsValidoDiceQueCampoFallaSinRepetirElValor(ProductorPropiedades propiedades, String campo) {
        assertThatThrownBy(() -> Productor.de(propiedades)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("huella.productor." + campo).hasMessageNotContaining("8989");
    }

    static Stream<Arguments> siNoEsValidoDiceQueCampoFallaSinRepetirElValor() {
        return Stream.of(
                Arguments.of(new ProductorPropiedades(null, NIF, null), "nombre-razon"),
                Arguments.of(new ProductorPropiedades("Uno", null, null), "nif"),
                Arguments.of(new ProductorPropiedades("Uno", NIF, new IdOtro("PT", "02", "X1")), "nif"),
                Arguments.of(new ProductorPropiedades("Uno", "89890001Z", null), "nif"),
                Arguments.of(new ProductorPropiedades("Uno", null, new IdOtro("PT", "07", "X1")), "id-otro.id-type"),
                Arguments.of(new ProductorPropiedades("Uno", null, new IdOtro("ES", "02", "X1")), "id-otro.id-type"),
                Arguments.of(new ProductorPropiedades("Uno", null, new IdOtro("ES ", "02", "X1")), "id-otro.id-type"));
    }

    @Test
    void sinProductorLaAplicacionNoArranca() {
        new ApplicationContextRunner().withUserConfiguration(ProductorPropiedades.Configuracion.class)
                .run(contexto -> assertThat(contexto).hasFailed().getFailure().hasStackTraceContaining("huella.productor.nombre-razon"));
    }
}
