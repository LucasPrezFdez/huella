package io.github.lucasprezfdez.huella.comun;

/** Sin el valor en el mensaje: puede ser el NIF de alguien. */
public class NifNoValido extends IllegalArgumentException {

    public NifNoValido() {
        super("El NIF no es correcto. Revisa los números y la letra.");
    }
}
