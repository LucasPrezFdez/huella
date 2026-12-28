package io.github.lucasprezfdez.huella.comun.web;

/** La petición es correcta, pero una regla de negocio no la deja pasar. Se responde 409. */
public class OperacionNoPermitida extends RuntimeException {

    public OperacionNoPermitida(String mensaje) {
        super(mensaje);
    }
}
