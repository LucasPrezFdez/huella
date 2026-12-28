package io.github.lucasprezfdez.huella.comun;

import java.math.BigDecimal;

public final class Decimales {

    private Decimales() {
    }

    /** Sin ceros de más ni exponente: {@code 2.500} es {@code "2.5"} y {@code 100} es {@code "100"}. */
    public static String texto(BigDecimal valor) {
        return valor.signum() == 0 ? "0" : valor.stripTrailingZeros().toPlainString();
    }
}
