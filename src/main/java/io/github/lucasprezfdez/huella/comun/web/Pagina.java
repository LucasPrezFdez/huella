package io.github.lucasprezfdez.huella.comun.web;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/** Una página de resultados, con un JSON propio que no depende de Spring Data. */
public record Pagina<T>(List<T> elementos, int pagina, int paginas, long total) {

    public static <E, T> Pagina<T> de(Page<E> origen, Function<E, T> vista) {
        return new Pagina<>(origen.map(vista).getContent(), origen.getNumber(), origen.getTotalPages(), origen.getTotalElements());
    }

    /** El orden lo decide cada consulta, no el parámetro {@code sort} de la petición. */
    public static Pageable sinOrden(Pageable pagina) {
        return PageRequest.of(pagina.getPageNumber(), pagina.getPageSize());
    }
}
