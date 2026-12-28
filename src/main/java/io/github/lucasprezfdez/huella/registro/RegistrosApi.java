package io.github.lucasprezfdez.huella.registro;

import io.github.lucasprezfdez.huella.comun.web.NoEncontrado;
import io.github.lucasprezfdez.huella.comun.web.Pagina;
import io.github.lucasprezfdez.huella.empresas.Empresas;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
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
@RequestMapping("/api/empresas/{empresaId}/registros")
class RegistrosApi {

    record RegistroVista(UUID id, int posicion, Registro.Tipo tipo, UUID facturaId, String numSerie, LocalDate fechaExpedicion,
            String generado, String huella) {

        static RegistroVista de(Registro r) {
            return new RegistroVista(r.id(), r.posicion(), r.tipo(), r.facturaId(), r.numSerie(), r.fechaExpedicion(), r.generado(), r.huella());
        }
    }

    private final Cadena cadena;
    private final Verificador verificador;
    private final Empresas empresas;

    RegistrosApi(Cadena cadena, Verificador verificador, Empresas empresas) {
        this.cadena = cadena;
        this.verificador = verificador;
        this.empresas = empresas;
    }

    /** Los más recientes primero. Con {@code facturaId}, solo los de esa factura. */
    @GetMapping
    @Transactional(readOnly = true)
    public Pagina<RegistroVista> listar(@PathVariable UUID empresaId, @RequestParam(required = false) UUID facturaId, Pageable pagina) {
        if (facturaId != null) {
            return Pagina.de(new PageImpl<>(cadena.deFactura(facturaId)), RegistroVista::de);
        }
        List<Registro> filas = cadena.ultimos((int) pagina.getOffset(), pagina.getPageSize());
        return Pagina.de(new PageImpl<>(filas, Pagina.sinOrden(pagina), cadena.contar()), RegistroVista::de);
    }

    @GetMapping("/verificacion")
    public Verificador.Resultado verificar(@PathVariable UUID empresaId) {
        return verificador.verificar();
    }

    /** El XML que se enviaría a la AEAT. La versión 1.0.0 no envía nada. */
    @GetMapping("/{registroId}/xml")
    @Transactional(readOnly = true)
    public ResponseEntity<String> xml(@PathVariable UUID empresaId, @PathVariable UUID registroId) {
        var registro = cadena.porId(registroId).orElseThrow(() -> new NoEncontrado("No existe ese registro"));
        var empresa = empresas.findById(empresaId).orElseThrow();
        var nombre = "%s-%s.xml".formatted(registro.numSerie(), registro.tipo().name().toLowerCase());
        return ResponseEntity.ok().contentType(new MediaType(MediaType.APPLICATION_XML, java.nio.charset.StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nombre).build().toString())
                .body(XmlDeRegistro.sobre(empresa.getRazonSocial(), empresa.getNif().valor(), registro.xml()));
    }
}
