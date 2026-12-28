package io.github.lucasprezfdez.huella.comun.web;

/** No existe, o es de otra empresa: hacia fuera es lo mismo. Se responde 404. */
public class NoEncontrado extends RuntimeException {

    public NoEncontrado(String mensaje) {
        super(mensaje);
    }
}
