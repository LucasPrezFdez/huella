package io.github.lucasprezfdez.huella.facturacion;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface Series extends JpaRepository<Serie, UUID> {

    List<Serie> findAllByOrderByCodigo();

    boolean existsByCodigo(String codigo);
}
