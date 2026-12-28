package io.github.lucasprezfdez.huella;

import io.github.lucasprezfdez.huella.empresas.Rol;
import io.github.lucasprezfdez.huella.empresas.sesion.UsuarioEnSesion;
import java.util.UUID;

/** Una empresa lista para facturar, creada por la API. */
public class Escenario {

    public final Api api;
    public final UUID empresa;
    public final UsuarioEnSesion administrador;
    public final String ruta;
    public final UUID cliente;
    public final UUID ordinaria;
    public final UUID simplificada;
    public final UUID rectificativa;
    public final UUID rectificativaSimplificada;

    public Escenario(Api api, Datos datos) {
        this.api = api;
        var nueva = datos.empresa();
        empresa = nueva.getId();
        administrador = datos.usuario(nueva, Rol.ADMINISTRADOR);
        ruta = "/api/empresas/" + empresa;
        cliente = api.crear(administrador, ruta + "/clientes", cliente("89890002E", "Cliente de prueba"));
        ordinaria = serie("F", "ORDINARIA");
        simplificada = serie("S", "SIMPLIFICADA");
        rectificativa = serie("R", "RECTIFICATIVA");
        rectificativaSimplificada = serie("RS", "RECTIFICATIVA_SIMPLIFICADA");
    }

    public UUID serie(String codigo, String tipo) {
        return api.crear(administrador, ruta + "/series", "{\"codigo\":\"" + codigo + "\",\"tipo\":\"" + tipo + "\"}");
    }

    public static String cliente(String nif, String nombre) {
        return """
                {"nif":"%s","nombre":"%s","domicilio":"Calle Real, 2","codigoPostal":"15001","municipio":"A Coruña"}""".formatted(nif, nombre);
    }

    public static String linea(String cantidad, String precio, String tipoIva) {
        return """
                {"descripcion":"Trabajo","cantidad":"%s","precio":"%s","descuento":"0","tipoIva":"%s"}""".formatted(cantidad, precio, tipoIva);
    }

    public String completa(String retencion, String... lineas) {
        return """
                {"tipo":"F1","serieId":"%s","clienteId":"%s","retencion":"%s","version":0,"lineas":[%s]}"""
                .formatted(ordinaria, cliente, retencion, String.join(",", lineas));
    }

    public String simplificada(String... lineas) {
        return """
                {"tipo":"F2","serieId":"%s","retencion":"0","version":0,"lineas":[%s]}""".formatted(simplificada, String.join(",", lineas));
    }

    public UUID borrador(String cuerpo) {
        return api.crear(administrador, ruta + "/facturas", cuerpo);
    }

    public Api.Respuesta emitir(UUID factura) {
        int version = ver(factura).leer("$.version");
        return api.post(administrador, ruta + "/facturas/" + factura + "/emitir", "{\"version\":" + version + "}");
    }

    public UUID emitida(String cuerpo) {
        var id = borrador(cuerpo);
        var respuesta = emitir(id);
        if (respuesta.estado() != 200) {
            throw new AssertionError(respuesta.toString());
        }
        return id;
    }

    public Api.Respuesta ver(UUID factura) {
        return api.get(administrador, ruta + "/facturas/" + factura);
    }

    public String rectificativa(String tipo, UUID serie) {
        return "{\"tipo\":\"" + tipo + "\",\"serieId\":\"" + serie + "\",\"motivo\":\"Devolución\"}";
    }
}
