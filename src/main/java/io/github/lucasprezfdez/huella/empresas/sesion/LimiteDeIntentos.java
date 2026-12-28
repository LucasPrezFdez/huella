package io.github.lucasprezfdez.huella.empresas.sesion;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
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

    /**
     * Apunta el intento antes de mirar la contraseña, que es lento: si se apuntara después, muchos a la vez pasarían todos.
     * Falso si ya no le quedan.
     */
    boolean intentar(String clave) {
        fallos.values().removeIf(this::caducado);
        var admitido = new AtomicBoolean();
        fallos.compute(clave, (k, antes) -> {
            int cuantos = antes == null || caducado(antes) ? 0 : antes.cuantos();
            admitido.set(cuantos < MAXIMO);
            return admitido.get() ? new Fallos(cuantos + 1, reloj.instant()) : antes;
        });
        return admitido.get();
    }

    /** El intento no llegó a comprobarse: no cuenta. */
    void devolver(String clave) {
        fallos.computeIfPresent(clave, (k, antes) -> antes.cuantos() == 1 ? null : new Fallos(antes.cuantos() - 1, antes.ultimo()));
    }

    void acierto(String clave) {
        fallos.remove(clave);
    }

    private boolean caducado(Fallos f) {
        return f.ultimo().plus(ESPERA).isBefore(reloj.instant());
    }
}
