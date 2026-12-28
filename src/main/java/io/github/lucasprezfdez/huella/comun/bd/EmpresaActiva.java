package io.github.lucasprezfdez.huella.comun.bd;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.slf4j.MDC;

/**
 * La empresa con la que trabaja el hilo actual. {@link TransaccionesConEmpresa} la fija en PostgreSQL al empezar cada
 * transacción. Un trabajo en otro hilo no la hereda: tiene que volver a fijarla.
 */
public final class EmpresaActiva {

    private static final ThreadLocal<UUID> ACTUAL = new ThreadLocal<>();

    private EmpresaActiva() {
    }

    public static Optional<UUID> actual() {
        return Optional.ofNullable(ACTUAL.get());
    }

    public static UUID obligatoria() {
        return actual().orElseThrow(() -> new IllegalStateException("No hay ninguna empresa activa"));
    }

    public static void fijar(UUID empresa) {
        ACTUAL.set(empresa);
        MDC.put("empresa", empresa.toString());
    }

    public static void quitar() {
        ACTUAL.remove();
        MDC.remove("empresa");
    }

    public static <T> T en(UUID empresa, Supplier<T> trabajo) {
        var anterior = actual();
        fijar(empresa);
        try {
            return trabajo.get();
        } finally {
            anterior.ifPresentOrElse(EmpresaActiva::fijar, EmpresaActiva::quitar);
        }
    }
}
