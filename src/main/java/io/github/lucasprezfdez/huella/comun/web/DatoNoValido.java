package io.github.lucasprezfdez.huella.comun.web;

/** Un campo del formulario está mal. Se responde 400 con el campo y el motivo. */
public class DatoNoValido extends RuntimeException {

    private final String campo;

    public DatoNoValido(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String campo() {
        return campo;
    }
}
