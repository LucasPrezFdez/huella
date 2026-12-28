package io.github.lucasprezfdez.huella.auditoria;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

interface EventosAuditoria extends Repository<EventoAuditoria, Long> {

    EventoAuditoria save(EventoAuditoria evento);

    Page<EventoAuditoria> findAllByOrderByIdDesc(Pageable pagina);
}
