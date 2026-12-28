package io.github.lucasprezfdez.huella.prototipo;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Variante A del ADR-003: todo con JPA y bloqueos pesimistas. */
@Component
class EmisorJpa implements Emisor {

    private final EntityManager em;

    EmisorJpa(EntityManager em) {
        this.em = em;
    }

    @Override
    @Transactional
    public int emitir(UUID empresa, UUID serie, LocalDate hoy, Runnable trasNumerar) {
        fijarEmpresa(empresa);
        em.find(CabezaPrototipo.class, empresa, LockModeType.PESSIMISTIC_WRITE);
        var id = new ContadorPrototipo.Id(empresa, serie, hoy.getYear());
        var contador = em.find(ContadorPrototipo.class, id, LockModeType.PESSIMISTIC_WRITE);
        boolean nuevo = contador == null;
        if (nuevo) {
            contador = new ContadorPrototipo(id);
        }
        int numero = contador.siguiente(hoy);
        if (nuevo) {
            em.persist(contador); // con los valores ya puestos: Hibernate inserta el estado de este momento
        }
        trasNumerar.run();
        em.persist(new FacturaPrototipo(empresa, serie, hoy.getYear(), numero));
        return numero;
    }

    @Override
    public void fijarEmpresa(UUID empresa) {
        em.createNativeQuery("SELECT set_config('huella.empresa_id', :empresa, true)", String.class)
                .setParameter("empresa", empresa.toString()).getSingleResult();
    }
}
