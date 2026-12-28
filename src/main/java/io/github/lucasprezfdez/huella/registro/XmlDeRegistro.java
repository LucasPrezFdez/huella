package io.github.lucasprezfdez.huella.registro;

import java.io.StringReader;
import java.io.StringWriter;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

/** Escribe y lee el XML de los registros, con los nombres y el orden de {@code SuministroInformacion.xsd}. */
final class XmlDeRegistro {

    static final String INFORMACION =
            "https://www2.agenciatributaria.gob.es/static_files/common/internet/dep/aplicaciones/es/aeat/tike/cont/ws/SuministroInformacion.xsd";
    static final String LR =
            "https://www2.agenciatributaria.gob.es/static_files/common/internet/dep/aplicaciones/es/aeat/tike/cont/ws/SuministroLR.xsd";
    static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd-MM-uuuu");
    private static final int MAXIMO_DESCRIPCION = 500;

    private final StringWriter texto = new StringWriter();
    private final XMLStreamWriter xml;

    private XmlDeRegistro() throws XMLStreamException {
        xml = XMLOutputFactory.newFactory().createXMLStreamWriter(texto);
    }

    static String alta(DatosAlta d, Registro anterior, SistemaInformatico.Bloque sistema, String generado, String huella) {
        return escribir("RegistroAlta", x -> {
            x.campo("IDVersion", "1.0");
            x.grupo("IDFactura", () -> x.factura("", d.emisor().valor(), d.numSerie(), d.fechaExpedicion()));
            x.campo("NombreRazonEmisor", d.nombreEmisor());
            x.campo("TipoFactura", d.tipo());
            if (d.rectificada() != null) {
                x.campo("TipoRectificativa", "I");
                x.grupo("FacturasRectificadas", () -> x.grupo("IDFacturaRectificada", () ->
                        x.factura("", d.emisor().valor(), d.rectificada().numSerie(), d.rectificada().fechaExpedicion())));
            }
            if (d.fechaOperacion() != null) {
                x.campo("FechaOperacion", FECHA.format(d.fechaOperacion()));
            }
            x.campo("DescripcionOperacion", recortar(d.descripcion()));
            if (d.destinatario() != null) {
                x.grupo("Destinatarios", () -> x.grupo("IDDestinatario", () -> {
                    x.campo("NombreRazon", d.destinatario().nombre());
                    x.campo("NIF", d.destinatario().nif().valor());
                }));
            }
            x.grupo("Desglose", () -> {
                for (var detalle : d.detalles()) {
                    x.grupo("DetalleDesglose", () -> {
                        x.campo("Impuesto", "01"); // IVA
                        x.campo("ClaveRegimen", "01"); // régimen general
                        x.campo("CalificacionOperacion", "S1"); // sujeta, no exenta y sin inversión del sujeto pasivo
                        x.campo("TipoImpositivo", detalle.tipoIva().toPlainString());
                        x.campo("BaseImponibleOimporteNoSujeto", detalle.base().toString());
                        x.campo("CuotaRepercutida", detalle.cuota().toString());
                    });
                }
            });
            x.campo("CuotaTotal", d.cuotaTotal().toString());
            x.campo("ImporteTotal", d.importeTotal().toString());
            x.fin(d.emisor().valor(), anterior, sistema, generado, huella);
        });
    }

    static String anulacion(DatosAnulacion d, Registro anterior, SistemaInformatico.Bloque sistema, String generado, String huella) {
        return escribir("RegistroAnulacion", x -> {
            x.campo("IDVersion", "1.0");
            x.grupo("IDFactura", () -> x.factura("Anulada", d.emisor().valor(), d.numSerie(), d.fechaExpedicion()));
            x.fin(d.emisor().valor(), anterior, sistema, generado, huella);
        });
    }

    /** El sobre que pide {@code SuministroLR.xsd}. El registro va dentro tal como se guardó. */
    static String sobre(String nombreEmisor, String nifEmisor, String registro) {
        String cabecera = escribir("Cabecera", x -> x.grupo("ObligadoEmision", () -> {
            x.campo("NombreRazon", nombreEmisor);
            x.campo("NIF", nifEmisor);
        })).replaceFirst("sf:Cabecera xmlns:sf=\"[^\"]*\"", "sfLR:Cabecera").replace("</sf:Cabecera>", "</sfLR:Cabecera>");
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<sfLR:RegFactuSistemaFacturacion xmlns:sfLR=\"" + LR + "\" xmlns:sf=\"" + INFORMACION
                + "\">" + cabecera + "<sfLR:RegistroFactura>" + registro + "</sfLR:RegistroFactura></sfLR:RegFactuSistemaFacturacion>\n";
    }

    // --- lectura

    static Element leer(String xml) {
        try {
            var fabrica = DocumentBuilderFactory.newNSInstance();
            fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            fabrica.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            var lector = fabrica.newDocumentBuilder();
            lector.setErrorHandler(null);
            return lector.parse(new InputSource(new StringReader(xml))).getDocumentElement();
        } catch (ParserConfigurationException e) {
            throw new IllegalStateException(e);
        } catch (Exception e) {
            throw new IllegalArgumentException("El XML no se puede leer", e);
        }
    }

    /** El texto de {@code Uno/Dos/Tres} a partir de la raíz, o vacío si no está. */
    static String texto(Element raiz, String ruta) {
        Element actual = raiz;
        for (String nombre : ruta.split("/")) {
            actual = hijo(actual, nombre);
            if (actual == null) {
                return "";
            }
        }
        return actual.getTextContent();
    }

    private static Element hijo(Element padre, String nombre) {
        for (Node n = padre.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element e && nombre.equals(e.getLocalName())) {
                return e;
            }
        }
        return null;
    }

    // --- escritura

    private interface Contenido {
        void escribir(XmlDeRegistro x) throws XMLStreamException;
    }

    private interface Bloque {
        void escribir() throws XMLStreamException;
    }

    private static String escribir(String raiz, Contenido contenido) {
        try {
            var x = new XmlDeRegistro();
            x.xml.writeStartElement("sf", raiz, INFORMACION);
            x.xml.writeNamespace("sf", INFORMACION);
            contenido.escribir(x);
            x.xml.writeEndElement();
            x.xml.close();
            return x.texto.toString();
        } catch (XMLStreamException e) {
            throw new IllegalStateException("No se ha podido escribir el XML del registro", e);
        }
    }

    private void campo(String nombre, String valor) throws XMLStreamException {
        xml.writeStartElement("sf", nombre, INFORMACION);
        xml.writeCharacters(valor);
        xml.writeEndElement();
    }

    private void grupo(String nombre, Bloque contenido) throws XMLStreamException {
        xml.writeStartElement("sf", nombre, INFORMACION);
        contenido.escribir();
        xml.writeEndElement();
    }

    private void factura(String sufijo, String emisor, String numSerie, LocalDate fecha) throws XMLStreamException {
        campo("IDEmisorFactura" + sufijo, emisor);
        campo("NumSerieFactura" + sufijo, numSerie);
        campo("FechaExpedicionFactura" + sufijo, FECHA.format(fecha));
    }

    /** Lo que llevan igual las altas y las anulaciones. */
    private void fin(String emisor, Registro anterior, SistemaInformatico.Bloque sistema, String generado, String huella)
            throws XMLStreamException {
        grupo("Encadenamiento", () -> {
            if (anterior == null) {
                campo("PrimerRegistro", "S");
            } else {
                grupo("RegistroAnterior", () -> {
                    factura("", emisor, anterior.numSerie(), anterior.fechaExpedicion());
                    campo("Huella", anterior.huella());
                });
            }
        });
        grupo("SistemaInformatico", () -> {
            var productor = sistema.productor();
            campo("NombreRazon", productor.nombreRazon());
            if (productor.nif() != null) {
                campo("NIF", productor.nif().valor());
            } else {
                grupo("IDOtro", () -> {
                    campo("CodigoPais", productor.idOtro().codigoPais());
                    campo("IDType", productor.idOtro().idType());
                    campo("ID", productor.idOtro().id());
                });
            }
            campo("NombreSistemaInformatico", SistemaInformatico.NOMBRE);
            campo("IdSistemaInformatico", SistemaInformatico.ID);
            campo("Version", sistema.version());
            campo("NumeroInstalacion", sistema.numeroInstalacion());
            campo("TipoUsoPosibleSoloVerifactu", SistemaInformatico.SOLO_VERIFACTU);
            campo("TipoUsoPosibleMultiOT", SistemaInformatico.MULTI_OT);
            campo("IndicadorMultiplesOT", sistema.variasEmpresas() ? "S" : "N");
        });
        campo("FechaHoraHusoGenRegistro", generado);
        campo("TipoHuella", "01"); // SHA-256
        campo("Huella", huella);
    }

    private static String recortar(String descripcion) {
        if (descripcion.length() <= MAXIMO_DESCRIPCION) {
            return descripcion;
        }
        int corte = MAXIMO_DESCRIPCION - 1;
        if (Character.isHighSurrogate(descripcion.charAt(corte - 1))) {
            corte--; // no partir un carácter que ocupa dos
        }
        return descripcion.substring(0, corte) + "…";
    }
}
