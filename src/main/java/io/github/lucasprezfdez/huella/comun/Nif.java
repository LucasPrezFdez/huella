package io.github.lucasprezfdez.huella.comun;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * NIF español normalizado, con su carácter de control comprobado (ADR-012). Que sea correcto no significa que exista.
 * {@code toString} no lo enseña, para que no acabe en un log.
 */
public record Nif(String valor) {

    private static final String LETRAS = "TRWAGMYFPDXBNJZSQVHLCKE";
    private static final String CONTROL_SOCIEDAD = "JABCDEFGHI";
    private static final Pattern PERSONA = Pattern.compile("[0-9XYZKLM][0-9]{7}[A-Z]");
    private static final Pattern SOCIEDAD = Pattern.compile("[A-HJNP-SUVW][0-9]{7}[0-9A-J]");

    public Nif {
        valor = normalizar(valor);
        if (!esCorrecto(valor)) {
            throw new NifNoValido();
        }
    }

    private static String normalizar(String texto) {
        String limpio = texto == null ? "" : texto.toUpperCase(Locale.ROOT).replaceAll("[\\s.-]", "");
        return limpio.length() == 11 && limpio.startsWith("ES") ? limpio.substring(2) : limpio;
    }

    private static boolean esCorrecto(String nif) {
        if (PERSONA.matcher(nif).matches()) {
            char primero = nif.charAt(0);
            String numero = switch (primero) {
                case 'X' -> "0" + nif.substring(1, 8);
                case 'Y' -> "1" + nif.substring(1, 8);
                case 'Z' -> "2" + nif.substring(1, 8);
                case 'K', 'L', 'M' -> nif.substring(1, 8);
                default -> nif.substring(0, 8);
            };
            return nif.charAt(8) == LETRAS.charAt(Integer.parseInt(numero) % 23);
        }
        return SOCIEDAD.matcher(nif).matches() && nif.charAt(8) == controlDeSociedad(nif);
    }

    private static char controlDeSociedad(String nif) {
        int suma = 0;
        for (int i = 1; i <= 7; i++) {
            int cifra = nif.charAt(i) - '0';
            int doble = cifra * 2;
            suma += i % 2 == 0 ? cifra : doble / 10 + doble % 10;
        }
        int control = (10 - suma % 10) % 10;
        return "NPQRSW".indexOf(nif.charAt(0)) >= 0 ? CONTROL_SOCIEDAD.charAt(control) : (char) ('0' + control);
    }

    @Override
    public String toString() {
        return "NIF oculto";
    }
}
