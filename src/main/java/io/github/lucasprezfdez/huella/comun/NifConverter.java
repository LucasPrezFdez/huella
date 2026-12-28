package io.github.lucasprezfdez.huella.comun;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
class NifConverter implements AttributeConverter<Nif, String> {

    @Override
    public String convertToDatabaseColumn(Nif nif) {
        return nif == null ? null : nif.valor();
    }

    @Override
    public Nif convertToEntityAttribute(String valor) {
        return valor == null ? null : new Nif(valor);
    }
}
