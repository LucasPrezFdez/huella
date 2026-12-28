package io.github.lucasprezfdez.huella.comun;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.Locale;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.BigRange;
import net.jqwik.api.constraints.Scale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

class ImporteTest {

    @ParameterizedTest
    @CsvSource({"28.245,28.25", "-28.245,-28.25", "0.125,0.13", "-0.125,-0.13", "100,100.00", "1E+2,100.00", "0,0.00"})
    void redondeaLaMitadAlejandoseDelCero(BigDecimal exacto, String texto) {
        assertThat(Importe.redondear(exacto)).hasToString(texto);
    }

    @Test
    void noRedondeaPorSorpresa() {
        assertThatThrownBy(() -> Importe.de("1.005")).isInstanceOf(ArithmeticException.class);
        assertThatThrownBy(() -> Importe.de("1000000000000")).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"es-ES", "en-US"})
    void suTextoNoDependeDelIdioma(String idioma) {
        Locale anterior = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag(idioma));
            assertThat(Importe.de("1234567.5")).hasToString("1234567.50");
        } finally {
            Locale.setDefault(anterior);
        }
    }

    @Test
    void enJsonEsUnTexto() {
        var json = JsonMapper.shared();
        assertThat(json.writeValueAsString(Importe.de("12.1"))).isEqualTo("\"12.10\"");
        assertThat(json.readValue("\"12.10\"", Importe.class)).isEqualTo(Importe.de("12.1"));
    }

    @Property
    void suTextoCabeEnElXsdYVuelveAlMismoValor(
            @ForAll @BigRange(min = "-999999999999.99", max = "999999999999.99") @Scale(2) BigDecimal valor) {
        Importe importe = new Importe(valor);
        assertThat(importe.toString()).matches("-?\\d{1,12}\\.\\d{2}");
        assertThat(Importe.de(importe.toString())).isEqualTo(importe);
    }
}
