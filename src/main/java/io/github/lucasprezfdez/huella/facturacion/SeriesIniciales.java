package io.github.lucasprezfdez.huella.facturacion;

import io.github.lucasprezfdez.huella.empresas.EmpresaCreada;
import java.util.List;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Una empresa nueva empieza con una serie de cada tipo, para poder facturar sin pasar antes por Ajustes. */
@Component
class SeriesIniciales {

    private final Series series;

    SeriesIniciales(Series series) {
        this.series = series;
    }

    /** Va en la transacción que crea la empresa: o se guarda todo o nada. */
    @EventListener
    void alCrear(EmpresaCreada evento) {
        var id = evento.empresaId();
        series.saveAll(List.of(new Serie(id, "F", Serie.Tipo.ORDINARIA), new Serie(id, "S", Serie.Tipo.SIMPLIFICADA),
                new Serie(id, "R", Serie.Tipo.RECTIFICATIVA), new Serie(id, "RS", Serie.Tipo.RECTIFICATIVA_SIMPLIFICADA),
                new Serie(id, "PRU", Serie.Tipo.PRUEBAS)));
    }
}
