package io.github.lucasprezfdez.huella.registro;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.util.Map;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import org.springframework.stereotype.Component;
import org.w3c.dom.ls.DOMImplementationLS;
import org.xml.sax.SAXException;

/** Valida contra los XSD de la AEAT. Los tres esquemas salen del propio programa: nunca se pide nada a la red. */
@Component
class EsquemaAeat {

    private static final Map<String, String> FICHEROS = Map.of(
            XmlDeRegistro.INFORMACION, "SuministroInformacion.xsd",
            "http://www.w3.org/2000/09/xmldsig#", "xmldsig-minimo.xsd");

    private final Schema esquema;

    EsquemaAeat() throws Exception {
        var ls = (DOMImplementationLS) DocumentBuilderFactory.newInstance().newDocumentBuilder().getDOMImplementation().getFeature("LS", "3.0");
        var fabrica = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        fabrica.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        fabrica.setResourceResolver((tipo, espacio, publico, sistema, base) -> {
            String fichero = FICHEROS.get(espacio);
            if (fichero == null) {
                throw new IllegalStateException("Esquema no previsto: " + espacio);
            }
            var entrada = ls.createLSInput();
            entrada.setSystemId(fichero);
            entrada.setByteStream(abrir(fichero));
            return entrada;
        });
        esquema = fabrica.newSchema(new StreamSource(abrir("SuministroLR.xsd")));
    }

    /** Vale para un registro suelto y para el sobre entero. */
    void validar(String xml) {
        try {
            var validador = esquema.newValidator();
            validador.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            validador.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            validador.validate(new StreamSource(new StringReader(xml)));
        } catch (SAXException e) {
            // El mensaje de la excepción lleva datos de la factura: no se copia al log.
            throw new IllegalStateException("El registro no cumple el esquema de la AEAT");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static InputStream abrir(String fichero) {
        var flujo = EsquemaAeat.class.getResourceAsStream("/aeat/" + fichero);
        if (flujo == null) {
            throw new IllegalStateException("Falta el esquema " + fichero);
        }
        return flujo;
    }
}
