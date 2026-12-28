package io.github.lucasprezfdez.huella.facturacion;

import io.github.lucasprezfdez.huella.comun.web.DatoNoValido;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/empresas/{empresaId}")
class LibroApi {

    private final Facturas facturas;

    LibroApi(Facturas facturas) {
        this.facturas = facturas;
    }

    @GetMapping("/libro")
    @Transactional(readOnly = true)
    public Libro ver(@PathVariable UUID empresaId, @RequestParam LocalDate desde, @RequestParam LocalDate hasta) {
        return libro(desde, hasta);
    }

    @GetMapping("/libro.csv")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> csv(@PathVariable UUID empresaId, @RequestParam LocalDate desde, @RequestParam LocalDate hasta) {
        return ResponseEntity.ok().contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("facturas-" + desde + "-" + hasta + ".csv").build().toString())
                .body(libro(desde, hasta).csv().getBytes(StandardCharsets.UTF_8));
    }

    private Libro libro(LocalDate desde, LocalDate hasta) {
        if (hasta.isBefore(desde)) {
            throw new DatoNoValido("hasta", "Tiene que ser posterior a la primera fecha");
        }
        if (hasta.isAfter(desde.plusYears(1))) {
            throw new DatoNoValido("hasta", "Como mucho, un año");
        }
        return Libro.de(desde, hasta, facturas.expedidasEntre(desde, hasta));
    }
}
