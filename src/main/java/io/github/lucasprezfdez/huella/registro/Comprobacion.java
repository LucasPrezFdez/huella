package io.github.lucasprezfdez.huella.registro;

import static io.github.lucasprezfdez.huella.registro.XmlDeRegistro.texto;

import java.util.ArrayList;
import java.util.List;
import org.w3c.dom.Element;

/** Compara un registro consigo mismo y con el anterior. No usa la base de datos. */
final class Comprobacion {

    private Comprobacion() {
    }

    /** Los motivos por los que un registro no cuadra. Vacío si todo está bien. */
    static List<String> problemas(Registro r, Registro anterior) {
        var problemas = new ArrayList<String>();
        int esperada = anterior == null ? 1 : anterior.posicion() + 1;
        if (r.posicion() != esperada) {
            problemas.add("Falta el registro " + esperada);
        }
        if (!r.sello().equals(r.selloCalculado(anterior == null ? Registro.SIN_SELLO : anterior.sello()))) {
            problemas.add("El contenido ha cambiado después de guardarlo");
        }
        try {
            comprobarXml(r, anterior, XmlDeRegistro.leer(r.xml()), problemas);
        } catch (IllegalArgumentException e) {
            problemas.add(e.getMessage());
        }
        return problemas;
    }

    private static void comprobarXml(Registro r, Registro anterior, Element xml, List<String> problemas) {
        boolean alta = r.tipo() == Registro.Tipo.ALTA;
        String sufijo = alta ? "" : "Anulada";
        String emisor = texto(xml, "IDFactura/IDEmisorFactura" + sufijo);
        String numSerie = texto(xml, "IDFactura/NumSerieFactura" + sufijo);
        String fecha = texto(xml, "IDFactura/FechaExpedicionFactura" + sufijo);
        String huellaAnterior = texto(xml, "Encadenamiento/RegistroAnterior/Huella");
        String generado = texto(xml, "FechaHoraHusoGenRegistro");
        if (!xml.getLocalName().equals(alta ? "RegistroAlta" : "RegistroAnulacion") || !numSerie.equals(r.numSerie())
                || !fecha.equals(XmlDeRegistro.FECHA.format(r.fechaExpedicion())) || !generado.equals(r.generado())
                || !texto(xml, "Huella").equals(r.huella())) {
            problemas.add("Las columnas no coinciden con el XML");
        }
        String calculada = alta
                ? Huella.deAlta(emisor, numSerie, fecha, texto(xml, "TipoFactura"), texto(xml, "CuotaTotal"), texto(xml, "ImporteTotal"), huellaAnterior, generado)
                : Huella.deAnulacion(emisor, numSerie, fecha, huellaAnterior, generado);
        if (!calculada.equals(r.huella())) {
            problemas.add("La huella no corresponde a los datos");
        }
        boolean enlaza = anterior == null
                ? "S".equals(texto(xml, "Encadenamiento/PrimerRegistro"))
                : huellaAnterior.equals(anterior.huella()) && texto(xml, "Encadenamiento/RegistroAnterior/NumSerieFactura").equals(anterior.numSerie());
        if (!enlaza) {
            problemas.add("No enlaza con el registro anterior");
        }
    }
}
