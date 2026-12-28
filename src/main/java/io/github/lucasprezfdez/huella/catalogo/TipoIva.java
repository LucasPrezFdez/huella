package io.github.lucasprezfdez.huella.catalogo;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
class TipoIva {

    enum Clase {
        GENERAL, REDUCIDO, SUPERREDUCIDO
    }

    @Id
    private Short id;
    @Enumerated(EnumType.STRING)
    private Clase clase;
    private BigDecimal porcentaje;
    private LocalDate vigenteDesde;
    private LocalDate vigenteHasta;

    Clase getClase() {
        return clase;
    }

    BigDecimal getPorcentaje() {
        return porcentaje;
    }
}
