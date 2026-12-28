package io.github.lucasprezfdez.huella.registro;

import io.github.lucasprezfdez.huella.comun.Nif;
import io.github.lucasprezfdez.huella.comun.NifNoValido;
import java.util.regex.Pattern;

/**
 * Quien firma el bloque {@code SistemaInformatico} de cada registro (ADR-012). Lleva NIF o {@code IDOtro}, nunca los dos.
 * {@code toString} no enseña el NIF.
 */
public record Productor(String nombreRazon, Nif nif, IdOtro idOtro) {

    public record IdOtro(String codigoPais, String idType, String id) { }

    private static final Pattern TIPO = Pattern.compile("0[2-6]");
    private static final Pattern PAIS = Pattern.compile("[A-Z]{2}");

    static Productor de(ProductorPropiedades p) {
        String nombre = texto(p.nombreRazon());
        exigir(!nombre.isEmpty() && nombre.length() <= 120, "nombre-razon", "tiene que tener de 1 a 120 caracteres");
        boolean hayNif = !texto(p.nif()).isEmpty();
        boolean hayOtro = p.idOtro() != null;
        exigir(hayNif != hayOtro, "nif", "hace falta el NIF o id-otro, y solo uno de los dos");
        return hayNif ? new Productor(nombre, nif(p.nif()), null) : new Productor(nombre, null, idOtro(p.idOtro()));
    }

    private static Nif nif(String valor) {
        try {
            return new Nif(valor);
        } catch (NifNoValido e) {
            throw error("nif", "no es un NIF correcto");
        }
    }

    private static IdOtro idOtro(ProductorPropiedades.IdOtro o) {
        String pais = texto(o.codigoPais());
        String tipo = texto(o.idType());
        String id = texto(o.id());
        exigir(TIPO.matcher(tipo).matches(), "id-otro.id-type", "tiene que ser de 02 a 06");
        exigir(PAIS.matcher(pais).matches(), "id-otro.codigo-pais", "tiene que ser un código de dos letras");
        exigir(!"ES".equals(pais) || "03".equals(tipo), "id-otro.id-type", "con país ES solo vale 03");
        exigir(!id.isEmpty() && id.length() <= 20, "id-otro.id", "tiene que tener de 1 a 20 caracteres");
        return new IdOtro(pais, tipo, id);
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor.strip();
    }

    private static void exigir(boolean cumple, String campo, String motivo) {
        if (!cumple) {
            throw error(campo, motivo);
        }
    }

    private static IllegalStateException error(String campo, String motivo) {
        return new IllegalStateException("Configuración huella.productor." + campo + ": " + motivo);
    }
}
