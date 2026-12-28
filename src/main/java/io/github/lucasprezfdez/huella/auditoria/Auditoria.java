package io.github.lucasprezfdez.huella.auditoria;

import io.github.lucasprezfdez.huella.comun.bd.EmpresaActiva;
import java.time.Clock;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Auditoria {

    private final EventosAuditoria eventos;
    private final Clock reloj;

    Auditoria(EventosAuditoria eventos, Clock reloj) {
        this.eventos = eventos;
        this.reloj = reloj;
    }

    /** Exige una transacción ya abierta: el evento y el cambio se confirman o se deshacen juntos. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void anotar(String accion, String detalle) {
        var sesion = SecurityContextHolder.getContext().getAuthentication();
        String usuario = sesion == null ? "sistema" : sesion.getName();
        eventos.save(new EventoAuditoria(EmpresaActiva.obligatoria(), reloj.instant(), usuario, accion, detalle));
    }
}
