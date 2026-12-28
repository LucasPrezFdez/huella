package io.github.lucasprezfdez.huella.catalogo;

import io.github.lucasprezfdez.huella.comun.Nif;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface Clientes extends JpaRepository<Cliente, UUID> {

    @Query("""
            SELECT c FROM Cliente c
             WHERE lower(c.nombre) LIKE lower(concat('%', :texto, '%'))
                OR cast(c.nif AS String) LIKE upper(concat('%', :texto, '%'))
             ORDER BY c.nombre, c.id""")
    Page<Cliente> buscar(String texto, Pageable pagina);

    Optional<Cliente> findByNif(Nif nif);
}
