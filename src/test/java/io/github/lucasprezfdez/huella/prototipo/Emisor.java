package io.github.lucasprezfdez.huella.prototipo;

import java.time.LocalDate;
import java.util.UUID;

interface Emisor {

    /** {@code trasNumerar} se ejecuta con el número ya tomado: sirve para provocar un fallo o mirar la transacción. */
    int emitir(UUID empresa, UUID serie, LocalDate hoy, Runnable trasNumerar);

    void fijarEmpresa(UUID empresa);
}
