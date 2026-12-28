package io.github.lucasprezfdez.huella.comun;

import org.springframework.boot.jackson.JacksonComponent;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.std.StdScalarDeserializer;

/**
 * Cambia por espacios los caracteres que el XML de la AEAT no admite. Llegan al pegar texto desde otros programas, y
 * dejarían un registro imposible de generar.
 */
@JacksonComponent
class TextoDeUnaLinea extends StdScalarDeserializer<String> {

    TextoDeUnaLinea() {
        super(String.class);
    }

    @Override
    public String deserialize(JsonParser json, DeserializationContext contexto) {
        String texto = json.getValueAsString();
        return texto == null ? null : texto.replaceAll("[\\p{Cntrl}\\p{Cs}\\uFFFE\\uFFFF]", " ");
    }
}
