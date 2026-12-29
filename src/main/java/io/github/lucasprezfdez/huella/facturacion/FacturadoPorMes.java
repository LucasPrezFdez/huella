package io.github.lucasprezfdez.huella.facturacion;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface FacturadoPorMes extends JpaRepository<FacturadoMes, LocalDate> {

    List<FacturadoMes> findByMesGreaterThanEqual(LocalDate desde);
}
