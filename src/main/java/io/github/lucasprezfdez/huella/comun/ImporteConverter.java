package io.github.lucasprezfdez.huella.comun;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.math.BigDecimal;

@Converter(autoApply = true)
class ImporteConverter implements AttributeConverter<Importe, BigDecimal> {

    @Override
    public BigDecimal convertToDatabaseColumn(Importe importe) {
        return importe == null ? null : importe.valor();
    }

    @Override
    public Importe convertToEntityAttribute(BigDecimal valor) {
        return valor == null ? null : new Importe(valor);
    }
}
