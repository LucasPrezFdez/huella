package io.github.lucasprezfdez.huella.facturacion.pdf;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class CodigoQrTest {

    /** El ejemplo del §4 de la especificación, letra por letra. huella escribe siempre dos decimales, como la plantilla del §5. */
    @Test
    void laUrlDelEjemploOficialCoincide() {
        assertThat(CodigoQr.url("89890001K", "12345678&G33", LocalDate.of(2024, 1, 1), "241.4"))
                .isEqualTo("https://prewww2.aeat.es/wlpl/TIKE-CONT/ValidarQR?nif=89890001K&numserie=12345678%26G33&fecha=01-01-2024&importe=241.4");
    }
}
