package io.github.lucasprezfdez.huella.catalogo;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface TiposIva extends Repository<TipoIva, Short> {

    @Query("""
            SELECT t FROM TipoIva t WHERE t.vigenteDesde <= :dia AND (t.vigenteHasta IS NULL OR t.vigenteHasta >= :dia)
            ORDER BY t.porcentaje DESC""")
    List<TipoIva> vigentes(LocalDate dia);
}
