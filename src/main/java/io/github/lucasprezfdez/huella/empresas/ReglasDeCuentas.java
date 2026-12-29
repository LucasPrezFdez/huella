package io.github.lucasprezfdez.huella.empresas;

import io.github.lucasprezfdez.huella.comun.web.DatoNoValido;
import io.github.lucasprezfdez.huella.comun.web.OperacionNoPermitida;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Lo que se exige a un correo y a una contraseña, y lo que protege a la demo pública (ADR-015). */
@Component
public class ReglasDeCuentas {

    private static final int MINIMO = 10;
    private static final int BYTES_DE_BCRYPT = 72; // lo que pasa de ahí, bcrypt no lo mira
    private static final String CORREO = "[^@\\s]+@[^@\\s]+\\.[^@\\s]+";

    private final boolean demo;
    private final Set<String> compartidos;

    ReglasDeCuentas(@Value("${huella.solo-nif-de-ejemplo:false}") boolean demo, @Value("${huella.usuarios-compartidos:}") Set<String> compartidos) {
        this.demo = demo;
        this.compartidos = compartidos;
    }

    public void comprobarClave(String campo, String clave) {
        if (clave == null || clave.length() < MINIMO) {
            throw new DatoNoValido(campo, "Al menos " + MINIMO + " caracteres");
        }
        if (clave.getBytes(StandardCharsets.UTF_8).length > BYTES_DE_BCRYPT) {
            throw new DatoNoValido(campo, "Es demasiado larga: como mucho, " + BYTES_DE_BCRYPT + " caracteres, y las letras con tilde cuentan doble");
        }
    }

    public void comprobarCorreoNuevo(String campo, String correo) {
        if (!correo.matches(CORREO)) {
            throw new DatoNoValido(campo, "No parece un correo");
        }
        if (demo && !correo.endsWith("@ejemplo.test")) {
            throw new DatoNoValido(campo, "En la demo tiene que acabar en @ejemplo.test: no escribas un correo real.");
        }
    }

    /** Si alguien cambiara la contraseña de un usuario compartido, dejaría fuera a los demás. */
    public void exigirQueNoSeaCompartido(String correo) {
        if (compartidos.contains(correo)) {
            throw new OperacionNoPermitida("Es un usuario de ejemplo y su contraseña es pública. Crea uno tuyo en Ajustes y entra con él.");
        }
    }
}
