package io.github.lucasprezfdez.huella.registro;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Los cuatro vectores oficiales. Sus fuentes están en {@code m0/huellas.mjs}. */
class HuellaTest {

    private static final String PRIMERA = "3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60";
    private static final String SEGUNDA = "F7B94CFD8924EDFF273501B01EE5153E4CE8F259766F88CF6ACB8935802A2B97";

    @Test
    void primerRegistro() {
        assertThat(Huella.deAlta("89890001K", "12345678/G33", "01-01-2024", "F1", "12.35", "123.45", null, "2024-01-01T19:20:30+01:00"))
                .isEqualTo(PRIMERA);
    }

    @Test
    void altaEncadenada() {
        assertThat(Huella.deAlta("89890001K", "12345679/G34", "01-01-2024", "F1", "12.35", "123.45", PRIMERA, "2024-01-01T19:20:35+01:00"))
                .isEqualTo(SEGUNDA);
    }

    @Test
    void anulacionEncadenada() {
        assertThat(Huella.deAnulacion("89890001K", "12345679/G34", "01-01-2024", SEGUNDA, "2024-01-01T19:20:40+01:00"))
                .isEqualTo("177547C0D57AC74748561D054A9CEC14B4C4EA23D1BEFD6F2E69E3A388F90C68");
    }

    @Test
    void registroDeEjemploDeLaAeat() {
        assertThat(Huella.deAlta("89890001K", "12345678-G66", "03-02-2025", "R3", "41.4", "241.4",
                "C9AF4AF1EF5EBBA700350DE3EEF12C2D355C56AC56F13DB2A25E0031BD2B7ED5", "2025-02-03T14:30:00+01:00"))
                .isEqualTo("FF954378B64ED331A9B2366AD317D86E9DEC1716B12DD0ACCB172A6DC4C105AA");
    }
}
