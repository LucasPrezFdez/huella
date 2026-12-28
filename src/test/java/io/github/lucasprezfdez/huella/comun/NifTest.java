package io.github.lucasprezfdez.huella.comun;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.stream.IntStream;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.Chars;
import net.jqwik.api.constraints.IntRange;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Solo hay escritos NIF de ejemplo de la AEAT. Los demás se generan en memoria y no se imprimen (ADR-012). */
class NifTest {

    private static final String EJEMPLO = "89890001K";

    @ParameterizedTest
    @ValueSource(strings = {EJEMPLO, "89890002E"})
    void admiteLosEjemplosDeLaAeat(String nif) {
        assertThat(new Nif(nif).valor()).isEqualTo(nif);
    }

    @Test
    void normalizaAntesDeValidar() {
        String conSignos = " es " + EJEMPLO.substring(0, 2) + "." + EJEMPLO.substring(2, 5) + "." + EJEMPLO.substring(5, 8) + "-k ";
        assertThat(new Nif(conSignos).valor()).isEqualTo(EJEMPLO);
        assertThat(new Nif(EJEMPLO.toLowerCase()).valor()).isEqualTo(EJEMPLO);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"89890001Z", "8989000K", "hola", "ES"})
    void rechazaLosMalFormadosSinRepetirlosEnElMensaje(String nif) {
        var error = assertThatThrownBy(() -> new Nif(nif)).isInstanceOf(NifNoValido.class);
        if (nif != null && nif.length() > 2) {
            error.hasMessageNotContaining(nif);
        }
    }

    @Test
    void noSeEnseñaAlImprimirlo() {
        assertThat(new Nif(EJEMPLO).toString()).doesNotContain("8989");
    }

    @Property
    void cadaNumeroTieneUnSoloCaracterDeControl(@ForAll @Chars({'X', 'Y', 'Z', 'K', 'L', 'M', '0', '5', '9'}) char primero,
            @ForAll @IntRange(max = 9_999_999) int numero) {
        assertThat(controlesValidos(primero, numero, 'A', 'Z')).isEqualTo(1);
    }

    @Property
    void cadaSociedadTieneUnSoloCaracterDeControl(
            @ForAll @Chars({'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'J', 'U', 'V'}) char forma,
            @ForAll @IntRange(max = 9_999_999) int numero) {
        assertThat(controlesValidos(forma, numero, '0', '9')).isEqualTo(1);
        assertThat(controlesValidos(forma, numero, 'A', 'Z')).isZero();
    }

    @Property
    void lasEntidadesLlevanLetraDeControl(@ForAll @Chars({'N', 'P', 'Q', 'R', 'S', 'W'}) char forma,
            @ForAll @IntRange(max = 9_999_999) int numero) {
        assertThat(controlesValidos(forma, numero, 'A', 'J')).isEqualTo(1);
        assertThat(controlesValidos(forma, numero, '0', '9')).isZero();
    }

    private static long controlesValidos(char primero, int numero, char desde, char hasta) {
        return IntStream.rangeClosed(desde, hasta).filter(control -> {
            try {
                new Nif(primero + "%07d".formatted(numero) + (char) control);
                return true;
            } catch (NifNoValido e) {
                return false;
            }
        }).count();
    }
}
