package io.github.lucasprezfdez.huella.registro;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Recorre la cadena entera de la empresa activa y recalcula cada registro. Qué no puede detectar está en el ADR-007. */
@Service
public class Verificador {

    private static final int LOTE = 500;

    public record Problema(int posicion, String numSerie, String motivo) { }

    public record Resultado(boolean correcta, int registros, List<Problema> problemas) { }

    private final Cadena cadena;

    Verificador(Cadena cadena) {
        this.cadena = cadena;
    }

    /** REPEATABLE READ: si alguien emite mientras tanto, la cabeza y los registros son de la misma foto. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Resultado verificar() {
        var cabeza = cadena.cabeza();
        var problemas = new ArrayList<Problema>();
        Registro anterior = null;
        int cuantos = 0;
        List<Registro> lote;
        do {
            lote = cadena.desde(anterior == null ? Integer.MIN_VALUE : anterior.posicion() + 1, LOTE);
            for (var registro : lote) {
                for (String motivo : Comprobacion.problemas(registro, anterior)) {
                    problemas.add(new Problema(registro.posicion(), registro.numSerie(), motivo));
                }
                anterior = registro;
                cuantos++;
            }
        } while (lote.size() == LOTE);
        int ultima = anterior == null ? 0 : anterior.posicion();
        String sello = anterior == null ? Registro.SIN_SELLO : anterior.sello();
        if (cabeza.posicion() != ultima || !cabeza.sello().equals(sello)) {
            problemas.add(new Problema(cabeza.posicion(), "", "El final de la cadena no es el que se guardó: faltan registros o han cambiado"));
        }
        return new Resultado(problemas.isEmpty(), cuantos, problemas);
    }
}
