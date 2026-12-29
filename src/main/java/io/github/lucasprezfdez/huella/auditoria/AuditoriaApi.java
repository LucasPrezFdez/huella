package io.github.lucasprezfdez.huella.auditoria;

import io.github.lucasprezfdez.huella.comun.web.Pagina;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/empresas/{empresaId}/auditoria")
class AuditoriaApi {

    record EventoVista(long id, Instant cuando, String usuario, String accion, String detalle) { }

    private final EventosAuditoria eventos;

    AuditoriaApi(EventosAuditoria eventos) {
        this.eventos = eventos;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public Pagina<EventoVista> listar(@PathVariable UUID empresaId, @RequestParam(required = false) String factura, Pageable pagina) {
        var orden = Pagina.sinOrden(pagina);
        return Pagina.de(factura == null ? eventos.findAllByOrderByIdDesc(orden) : eventos.deFactura(factura, orden),
                e -> new EventoVista(e.getId(), e.getCuando(), e.getUsuario(), e.getAccion(), e.getDetalle()));
    }
}
