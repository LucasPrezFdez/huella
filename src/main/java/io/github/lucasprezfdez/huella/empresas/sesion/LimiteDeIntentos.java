package io.github.lucasprezfdez.huella.empresas.sesion;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Tras cinco fallos seguidos, frena un minuto los intentos con ese correo desde esa dirección. Cuenta las dos cosas
 * juntas para que nadie pueda dejar fuera a otro usuario. Vive en memoria: vale para una sola instancia.
 */
@Component
class LimiteDeIntentos {

    static final int MAXIMO = 5;
    static final Duration ESPERA = Duration.ofMinutes(1);

    private record Fallos(int cuantos, Instant ultimo) { }

    private final Map<String, Fallos> fallos = new ConcurrentHashMap<>();
    private final Clock reloj;

    LimiteDeIntentos(Clock reloj) {
        this.reloj = reloj;
    }

    boolean frenado(String clave) {
        var f = fallos.get(clave);
        return f != null && f.cuantos() >= MAXIMO && !caducado(f);
    }

    void fallo(String clave) {
        fallos.values().removeIf(this::caducado);
        fallos.merge(clave, new Fallos(1, reloj.instant()), (antes, nuevo) -> new Fallos(antes.cuantos() + 1, nuevo.ultimo()));
    }

    void acierto(String clave) {
        fallos.remove(clave);
    }

    private boolean caducado(Fallos f) {
        return f.ultimo().plus(ESPERA).isBefore(reloj.instant());
    }
}
