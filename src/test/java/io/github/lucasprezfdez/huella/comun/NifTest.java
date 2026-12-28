package io.github.lucasprezfdez.huella.comun;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.stream.IntStream;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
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
    void cadaNumeroTieneUnSoloCaracterDeControl(@ForAll("personas") SinControl nif) {
        assertThat(nif.controlesValidos('A', 'Z')).isEqualTo(1);
    }

    @Property
    void cadaSociedadTieneUnSoloCaracterDeControl(@ForAll("sociedades") SinControl nif) {
        assertThat(nif.controlesValidos('0', '9')).isEqualTo(1);
        assertThat(nif.controlesValidos('A', 'Z')).isZero();
    }

    @Property
    void lasEntidadesLlevanLetraDeControl(@ForAll("entidades") SinControl nif) {
        assertThat(nif.controlesValidos('A', 'J')).isEqualTo(1);
        assertThat(nif.controlesValidos('0', '9')).isZero();
    }

    @Property
    void TEMPORAL_queImprimeJqwikAlFallar(@ForAll("personas") SinControl nif) {
        assertThat(nif.controlesValidos('A', 'Z')).isEqualTo(2);
    }

    @Provide
    Arbitrary<SinControl> personas() {
        return conPrimero("0123456789XYZKLM");
    }

    @Provide
    Arbitrary<SinControl> sociedades() {
        return conPrimero("ABCDEFGHJUV");
    }

    @Provide
    Arbitrary<SinControl> entidades() {
        return conPrimero("NPQRSW");
    }

    private static Arbitrary<SinControl> conPrimero(String primeros) {
        return Combinators.combine(Arbitraries.chars().with(primeros), Arbitraries.integers().between(0, 9_999_999))
                .as(SinControl::new);
    }

    /** Un NIF sin su último carácter. No es un record para que jqwik no enseñe sus campos en el log público de la CI. */
    static final class SinControl {

        private final String cuerpo;

        SinControl(char primero, int numero) {
            cuerpo = primero + "%07d".formatted(numero);
        }

        long controlesValidos(char desde, char hasta) {
            return IntStream.rangeClosed(desde, hasta).filter(control -> {
                try {
                    new Nif(cuerpo + (char) control);
                    return true;
                } catch (NifNoValido e) {
                    return false;
                }
            }).count();
        }

        @Override
        public String toString() {
            return "NIF oculto";
        }
    }
}
