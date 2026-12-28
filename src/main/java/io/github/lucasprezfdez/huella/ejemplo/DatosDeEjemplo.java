package io.github.lucasprezfdez.huella.ejemplo;

import io.github.lucasprezfdez.huella.catalogo.Catalogo;
import io.github.lucasprezfdez.huella.comun.Nif;
import io.github.lucasprezfdez.huella.comun.bd.EmpresaActiva;
import io.github.lucasprezfdez.huella.empresas.Empresa;
import io.github.lucasprezfdez.huella.empresas.Empresas;
import io.github.lucasprezfdez.huella.empresas.Pertenencia;
import io.github.lucasprezfdez.huella.empresas.Pertenencias;
import io.github.lucasprezfdez.huella.empresas.Rol;
import io.github.lucasprezfdez.huella.empresas.Usuario;
import io.github.lucasprezfdez.huella.empresas.Usuarios;
import io.github.lucasprezfdez.huella.facturacion.Borradores;
import io.github.lucasprezfdez.huella.facturacion.Borradores.Datos;
import io.github.lucasprezfdez.huella.facturacion.Borradores.DatosLinea;
import io.github.lucasprezfdez.huella.facturacion.Cobranza;
import io.github.lucasprezfdez.huella.facturacion.Emision;
import io.github.lucasprezfdez.huella.facturacion.Factura;
import io.github.lucasprezfdez.huella.facturacion.MedioDeCobro;
import io.github.lucasprezfdez.huella.facturacion.Serie;
import io.github.lucasprezfdez.huella.facturacion.Series;
import io.github.lucasprezfdez.huella.facturacion.TipoFactura;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Llena una base de datos vacía con dos empresas, un usuario por rol y facturas de cada tipo. Pasa por los mismos
 * servicios que la aplicación, así que las facturas tienen número, registro y auditoría de verdad. Los NIF y los nombres
 * son los de los ejemplos de la AEAT (ADR-012).
 */
@Component
@Profile("ejemplo")
class DatosDeEjemplo implements ApplicationRunner {

    /** Es pública: está en el README y solo abre la demo. */
    static final String CLAVE = "prueba-huella";

    private static final String UNO = "89890001K";
    private static final String DOS = "89890002E";
    private static final Logger LOG = LoggerFactory.getLogger(DatosDeEjemplo.class);

    private final Empresas empresas;
    private final Usuarios usuarios;
    private final Pertenencias pertenencias;
    private final PasswordEncoder cifrador;
    private final Catalogo catalogo;
    private final Series series;
    private final Borradores borradores;
    private final Emision emision;
    private final Cobranza cobranza;
    private final Clock reloj;
    private final TransactionTemplate transaccion;

    DatosDeEjemplo(Empresas empresas, Usuarios usuarios, Pertenencias pertenencias, PasswordEncoder cifrador, Catalogo catalogo, Series series,
            Borradores borradores, Emision emision, Cobranza cobranza, Clock reloj, TransactionTemplate transaccion) {
        this.empresas = empresas;
        this.usuarios = usuarios;
        this.pertenencias = pertenencias;
        this.cifrador = cifrador;
        this.catalogo = catalogo;
        this.series = series;
        this.borradores = borradores;
        this.emision = emision;
        this.cobranza = cobranza;
        this.reloj = reloj;
        this.transaccion = transaccion;
    }

    @Override
    public void run(ApplicationArguments argumentos) {
        if (empresas.count() == 0) {
            transaccion.executeWithoutResult(t -> darDeAlta());
        }
        var uno = empresa(UNO);
        var dos = empresa(DOS);
        facturarSiFalta(uno, dos);
        facturarSiFalta(dos, uno);
    }

    /** Todo o nada: si el primer arranque se corta a medias, el siguiente la rellena entera. */
    private void facturarSiFalta(Empresa empresa, Empresa otra) {
        EmpresaActiva.en(empresa.getId(), () -> transaccion.execute(t -> {
            if (series.count() == 0) {
                facturar(empresa, otra);
                LOG.info("Datos de ejemplo cargados");
            }
            return null;
        }));
    }

    private Empresa empresa(String nif) {
        return empresas.findAll().stream().filter(e -> e.getNif().valor().equals(nif)).findFirst().orElseThrow();
    }

    private void darDeAlta() {
        var uno = new Empresa(new Nif(UNO), "CERTIFICADO UNO TELEMATICAS", "Calle Mayor, 1", "28013", "Madrid", false);
        var dos = new Empresa(new Nif(DOS), "CERTIFICADO DOS TELEMATICAS", "Rúa Real, 25", "15003", "A Coruña", true);
        empresas.saveAll(List.of(uno, dos));
        var administracion = usuario("admin@ejemplo.test", "Administración");
        var facturacion = usuario("facturacion@ejemplo.test", "Facturación");
        var gestoria = usuario("consulta@ejemplo.test", "Gestoría");
        pertenencias.saveAll(List.of(
                new Pertenencia(administracion, uno, Rol.ADMINISTRADOR), new Pertenencia(administracion, dos, Rol.ADMINISTRADOR),
                new Pertenencia(facturacion, uno, Rol.FACTURACION), new Pertenencia(facturacion, dos, Rol.CONSULTA),
                new Pertenencia(gestoria, uno, Rol.CONSULTA), new Pertenencia(gestoria, dos, Rol.CONSULTA)));
    }

    private Usuario usuario(String correo, String nombre) {
        return usuarios.save(new Usuario(correo, nombre, cifrador.encode(CLAVE)));
    }

    private void facturar(Empresa empresa, Empresa otra) {
        var id = empresa.getId();
        UUID cliente = catalogo.nuevoCliente(id, otra.getNif(), otra.getRazonSocial(), otra.getDomicilio(), otra.getCodigoPostal(), otra.getMunicipio());
        catalogo.nuevoProducto(id, "Hora de consultoría", new BigDecimal("45"), "GENERAL");
        catalogo.nuevoProducto(id, "Mantenimiento web, un mes", new BigDecimal("120"), "GENERAL");
        catalogo.nuevoProducto(id, "Café en grano, 1 kg", new BigDecimal("18.50"), "REDUCIDO");
        catalogo.nuevoProducto(id, "Manual impreso", new BigDecimal("24.04"), "SUPERREDUCIDO");
        var ordinaria = serie(id, "F", Serie.Tipo.ORDINARIA);
        var simplificada = serie(id, "S", Serie.Tipo.SIMPLIFICADA);
        var rectificativa = serie(id, "R", Serie.Tipo.RECTIFICATIVA);
        var rectificativaSimplificada = serie(id, "RS", Serie.Tipo.RECTIFICATIVA_SIMPLIFICADA);
        serie(id, "PRU", Serie.Tipo.PRUEBAS);

        var horas = linea("Hora de consultoría", "12", "45", "0", "21");
        var web = linea("Mantenimiento web, un mes", "1", "120", "0", "21");
        var cafe = linea("Café en grano, 1 kg", "3", "18.50", "5", "10");
        var manual = linea("Manual impreso", "2", "24.04", "0", "4");

        var cobrada = emitir(id, completa(ordinaria, cliente, "15", horas));
        var aMedias = emitir(id, completa(ordinaria, cliente, "0", web, cafe, manual));
        var devuelta = emitir(id, completa(ordinaria, cliente, "0", linea("Manual impreso", "10", "24.04", "10", "4")));
        var porError = emitir(id, completa(ordinaria, cliente, "0", web));
        emitir(id, simplificada(simplificada, cafe));
        var ticket = emitir(id, simplificada(simplificada, manual, cafe));
        emitir(id, borradores.rectificar(id, devuelta.getId(), TipoFactura.R1, rectificativa, "Devolución de todos los ejemplares"));
        emitir(id, borradores.rectificar(id, ticket.getId(), TipoFactura.R5, rectificativaSimplificada, "Devolución del pedido"));
        emision.anular(porError.getId());
        emitir(id, completa(ordinaria, cliente, "0", horas, web));
        cobrar(id, cobrada, "572.40", MedioDeCobro.TRANSFERENCIA);
        cobrar(id, aMedias, "100", MedioDeCobro.TARJETA);
        borradores.crear(id, completa(ordinaria, cliente, "0", web, linea("Hora de consultoría", "2.5", "45", "0", "21")));
    }

    private UUID serie(UUID empresa, String codigo, Serie.Tipo tipo) {
        return series.save(new Serie(empresa, codigo, tipo)).getId();
    }

    private Factura emitir(UUID empresa, Datos datos) {
        return emitir(empresa, borradores.crear(empresa, datos));
    }

    private Factura emitir(UUID empresa, Factura borrador) {
        return emision.emitir(empresa, borrador.getId(), borrador.getVersion());
    }

    private void cobrar(UUID empresa, Factura factura, String importe, MedioDeCobro medio) {
        cobranza.anotar(empresa, factura.getId(), LocalDate.now(reloj), new BigDecimal(importe), medio);
    }

    private static Datos completa(UUID serie, UUID cliente, String retencion, DatosLinea... lineas) {
        return new Datos(TipoFactura.F1, serie, cliente, null, 30, new BigDecimal(retencion), null, List.of(lineas));
    }

    private static Datos simplificada(UUID serie, DatosLinea... lineas) {
        return new Datos(TipoFactura.F2, serie, null, null, 0, BigDecimal.ZERO, null, List.of(lineas));
    }

    private static DatosLinea linea(String descripcion, String cantidad, String precio, String descuento, String tipoIva) {
        return new DatosLinea(descripcion, new BigDecimal(cantidad), new BigDecimal(precio), new BigDecimal(descuento), new BigDecimal(tipoIva));
    }
}
