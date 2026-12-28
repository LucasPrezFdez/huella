package io.github.lucasprezfdez.huella.comun;

import io.github.lucasprezfdez.huella.comun.web.DatoNoValido;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Convierte el texto de un formulario en un NIF. En la demo solo admite los de ejemplo de la AEAT (ADR-012). */
@Component
public class ValidadorNif {

    private final boolean soloEjemplos;
    private final Set<String> ejemplos;

    ValidadorNif(@Value("${huella.solo-nif-de-ejemplo:false}") boolean soloEjemplos) {
        this.soloEjemplos = soloEjemplos;
        this.ejemplos = leerEjemplos();
    }

    public Nif validar(String campo, String texto) {
        Nif nif;
        try {
            nif = new Nif(texto);
        } catch (NifNoValido e) {
            throw new DatoNoValido(campo, e.getMessage());
        }
        if (soloEjemplos && !ejemplos.contains(nif.valor())) {
            throw new DatoNoValido(campo, "En la demo solo se admiten los NIF de ejemplo de la AEAT: no escribas uno real.");
        }
        return nif;
    }

    private static Set<String> leerEjemplos() {
        try {
            return new ClassPathResource("nif-permitidos.txt").getContentAsString(StandardCharsets.UTF_8).lines()
                    .filter(l -> !l.isBlank() && !l.startsWith("#")).map(l -> l.split("\\s+")[0])
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
