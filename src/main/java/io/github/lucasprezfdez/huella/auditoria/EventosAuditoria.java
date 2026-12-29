package io.github.lucasprezfdez.huella.auditoria;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface EventosAuditoria extends Repository<EventoAuditoria, Long> {

    EventoAuditoria save(EventoAuditoria evento);

    Page<EventoAuditoria> findAllByOrderByIdDesc(Pageable pagina);

    /** Las anotaciones empiezan por el número de la factura, y las de una rectificativa acaban por el de la que corrige. */
    @Query("""
            SELECT e FROM EventoAuditoria e
             WHERE e.detalle = :numero OR e.detalle LIKE concat(:numero, ': %') OR e.detalle LIKE concat('% de ', :numero)
             ORDER BY e.id DESC""")
    Page<EventoAuditoria> deFactura(String numero, Pageable pagina);
}
