package io.github.lucasprezfdez.huella.catalogo;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface Productos extends JpaRepository<Producto, UUID> {

    @Query("SELECT p FROM Producto p WHERE lower(p.nombre) LIKE lower(concat('%', :texto, '%')) ORDER BY p.nombre, p.id")
    Page<Producto> buscar(String texto, Pageable pagina);
}
