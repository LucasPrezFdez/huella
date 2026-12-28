package io.github.lucasprezfdez.huella.comun;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Dinero en euros, siempre con dos decimales. Su texto es el mismo en la API, el XML, el QR y la huella (ADR-006). */
public record Importe(BigDecimal valor) implements Comparable<Importe> {

    public static final Importe CERO = new Importe(BigDecimal.ZERO);
    private static final BigDecimal LIMITE = new BigDecimal("1000000000000"); // 12 enteros, como ImporteSgn12.2Type

    /** Falla si sobran decimales: ningún importe se redondea sin que alguien lo pida. */
    public Importe {
        valor = valor.setScale(2, RoundingMode.UNNECESSARY);
        if (valor.abs().compareTo(LIMITE) >= 0) {
            throw new IllegalArgumentException("El importe no cabe en 12 cifras enteras");
        }
    }

    @JsonCreator
    public static Importe de(String texto) {
        return new Importe(new BigDecimal(texto));
    }

    /** El único redondeo de la aplicación: al céntimo, y la mitad se aleja del cero. */
    public static Importe redondear(BigDecimal exacto) {
        return new Importe(exacto.setScale(2, RoundingMode.HALF_UP));
    }

    public Importe mas(Importe otro) {
        return new Importe(valor.add(otro.valor));
    }

    public Importe menos(Importe otro) {
        return new Importe(valor.subtract(otro.valor));
    }

    public boolean esNegativo() {
        return valor.signum() < 0;
    }

    @Override
    public int compareTo(Importe otro) {
        return valor.compareTo(otro.valor);
    }

    @Override
    @JsonValue
    public String toString() {
        return valor.toPlainString();
    }
}
