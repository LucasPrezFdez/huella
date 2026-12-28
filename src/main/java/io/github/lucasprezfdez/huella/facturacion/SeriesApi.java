package io.github.lucasprezfdez.huella.facturacion;

import io.github.lucasprezfdez.huella.auditoria.Auditoria;
import io.github.lucasprezfdez.huella.comun.web.DatoNoValido;
import io.github.lucasprezfdez.huella.comun.web.SoloAdministrador;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/empresas/{empresaId}/series")
class SeriesApi {

    record SerieVista(UUID id, String codigo, Serie.Tipo tipo) {

        static SerieVista de(Serie s) {
            return new SerieVista(s.getId(), s.getCodigo(), s.getTipo());
        }
    }

    record NuevaSerie(
            @NotNull(message = "Escribe el código")
            @Pattern(regexp = "[A-Z0-9]{1,10}", message = "De 1 a 10 mayúsculas sin Ñ o cifras") String codigo,
            @NotNull(message = "Elige el tipo") Serie.Tipo tipo) { }

    private final Series series;
    private final Auditoria auditoria;

    SeriesApi(Series series, Auditoria auditoria) {
        this.series = series;
        this.auditoria = auditoria;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<SerieVista> listar(@PathVariable UUID empresaId) {
        return series.findAllByOrderByCodigo().stream().map(SerieVista::de).toList();
    }

    @PostMapping
    @SoloAdministrador
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public SerieVista crear(@PathVariable UUID empresaId, @Valid @RequestBody NuevaSerie nueva) {
        if (nueva.codigo().startsWith("PRU") != (nueva.tipo() == Serie.Tipo.PRUEBAS)) {
            throw new DatoNoValido("codigo", "El código de las series de pruebas, y solo el de ellas, empieza por PRU");
        }
        if (series.existsByCodigo(nueva.codigo())) {
            throw new DatoNoValido("codigo", "Ya tienes una serie con ese código");
        }
        var serie = series.save(new Serie(empresaId, nueva.codigo(), nueva.tipo()));
        auditoria.anotar("Serie creada", serie.getCodigo() + " (" + serie.getTipo() + ")");
        return SerieVista.de(serie);
    }
}
