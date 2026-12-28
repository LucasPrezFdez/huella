package io.github.lucasprezfdez.huella.facturacion;

import io.github.lucasprezfdez.huella.auditoria.Auditoria;
import io.github.lucasprezfdez.huella.catalogo.Catalogo;
import io.github.lucasprezfdez.huella.comun.Importe;
import io.github.lucasprezfdez.huella.comun.web.DatoNoValido;
import io.github.lucasprezfdez.huella.comun.web.NoEncontrado;
import io.github.lucasprezfdez.huella.comun.web.OperacionNoPermitida;
import io.github.lucasprezfdez.huella.facturacion.calculo.LineaCalculo;
import io.github.lucasprezfdez.huella.facturacion.calculo.Totales;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Todo lo que se puede hacer con una factura antes de emitirla. Ninguna de estas operaciones gasta un número. */
@Service
public class Borradores {

    public record DatosLinea(String descripcion, BigDecimal cantidad, BigDecimal precio, BigDecimal descuento, BigDecimal tipoIva) {

        LineaCalculo calculo() {
            return new LineaCalculo(cantidad, precio, descuento, tipoIva);
        }
    }

    public record Datos(TipoFactura tipo, UUID serieId, UUID clienteId, LocalDate fechaOperacion, Integer diasPago, BigDecimal retencion,
            String motivo, List<DatosLinea> lineas) { }

    private static final int ANIOS_ATRAS = 20; // la AEAT rechaza las operaciones más antiguas (error 1134)
    private static final Importe MACRODATO = Importe.de("100000000.00"); // desde aquí el registro pide un campo que no escribimos

    private final Facturas facturas;
    private final Series series;
    private final Catalogo catalogo;
    private final Auditoria auditoria;
    private final Clock reloj;

    Borradores(Facturas facturas, Series series, Catalogo catalogo, Auditoria auditoria, Clock reloj) {
        this.facturas = facturas;
        this.series = series;
        this.catalogo = catalogo;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    /** Los totales de unas líneas sin guardar nada, para que la interfaz no haga cuentas. */
    public static Totales calcular(List<DatosLinea> lineas, BigDecimal retencion) {
        var totales = cabe(() -> Totales.calcular(lineas.stream().map(DatosLinea::calculo).toList(), retencion));
        if (totales.total().valor().abs().compareTo(MACRODATO.valor()) >= 0) {
            throw demasiadoGrande();
        }
        return totales;
    }

    @Transactional
    public Factura crear(UUID empresaId, Datos datos) {
        if (datos.tipo().esRectificativa()) {
            throw new DatoNoValido("tipo", "Una rectificativa se crea desde la factura que corrige");
        }
        var factura = new Factura(empresaId, reloj.instant(), datos.tipo(), null);
        rellenar(empresaId, factura, datos);
        auditoria.anotar("Borrador creado", datos.tipo().name());
        return facturas.save(factura);
    }

    @Transactional
    public Factura cambiar(UUID empresaId, UUID id, int version, Datos datos) {
        var factura = facturas.bloquear(id).orElseThrow(Borradores::noExiste);
        factura.exigirBorrador();
        factura.exigirVersion(version);
        if (factura.getTipo().esRectificativa() ? datos.tipo() != factura.getTipo() : datos.tipo().esRectificativa()) {
            throw new DatoNoValido("tipo", "Un borrador no puede pasar a ser rectificativa ni dejar de serlo");
        }
        rellenar(empresaId, factura, datos);
        auditoria.anotar("Borrador cambiado", factura.getTipo().name());
        return facturas.saveAndFlush(factura);
    }

    @Transactional
    public void descartar(UUID id, int version) {
        var factura = facturas.bloquear(id).orElseThrow(Borradores::noExiste);
        factura.exigirBorrador();
        factura.exigirVersion(version);
        factura.descartar();
        auditoria.anotar("Borrador descartado", factura.getTipo().name());
    }

    /**
     * Crea el borrador que corrige una factura, por diferencias. Sale como abono total, con las cantidades en negativo:
     * para un abono parcial se cambian las líneas.
     */
    @Transactional
    public Factura rectificar(UUID empresaId, UUID id, TipoFactura tipo, UUID serieId, String motivo) {
        var original = facturas.findById(id).orElseThrow(Borradores::noExiste);
        if (original.getEstado() != Factura.Estado.EMITIDA) {
            throw new OperacionNoPermitida("Solo se puede rectificar una factura emitida");
        }
        if (original.getSerie().getTipo() == Serie.Tipo.PRUEBAS) {
            throw new OperacionNoPermitida("Una factura de pruebas no se rectifica: anúlala");
        }
        if (original.getTipo().esRectificativa()) {
            throw new OperacionNoPermitida("Una rectificativa no se puede rectificar en esta versión");
        }
        if (!original.getTipo().rectificativas().contains(tipo)) {
            throw new DatoNoValido("tipo", "Una " + original.getTipo() + " se corrige con " + original.getTipo().rectificativas()
                    .stream().map(Enum::name).sorted().collect(Collectors.joining(" o ")));
        }
        if (facturas.rectificativaDe(id).isPresent()) {
            throw new OperacionNoPermitida("Esta factura ya tiene una rectificativa");
        }
        var factura = new Factura(empresaId, reloj.instant(), tipo, original);
        var lineas = original.getLineas().stream()
                .map(l -> new DatosLinea(l.descripcion(), l.cantidad().negate(), l.precio(), l.descuento(), l.tipoIva())).toList();
        rellenar(empresaId, factura, new Datos(tipo, serieId, original.getClienteId(), null, null, original.getRetencion(), motivo, lineas));
        auditoria.anotar("Rectificativa creada", tipo + " de " + original.getNumSerie());
        // Dos peticiones a la vez pasan la comprobación de arriba: la segunda la para el índice único.
        return facturas.saveAndFlush(factura);
    }

    private void rellenar(UUID empresaId, Factura factura, Datos datos) {
        var original = factura.getRectificadaId() == null ? null : facturas.findById(factura.getRectificadaId()).orElseThrow();
        var serie = series.findById(datos.serieId()).orElseThrow(() -> new DatoNoValido("serieId", "No existe esa serie"));
        if (!datos.tipo().cabeEn(serie.getTipo())) {
            throw new DatoNoValido("serieId", "Una " + datos.tipo() + " no puede ir en una serie de ese tipo");
        }
        if (!datos.tipo().llevaCliente() && datos.retencion().signum() != 0) {
            throw new DatoNoValido("retencion", "Una factura simplificada no lleva retención");
        }
        var hoy = LocalDate.now(reloj);
        if (datos.fechaOperacion() != null && datos.fechaOperacion().isAfter(hoy)) {
            throw new DatoNoValido("fechaOperacion", "No puede ser posterior a hoy");
        }
        if (datos.fechaOperacion() != null && datos.fechaOperacion().isBefore(hoy.minusYears(ANIOS_ATRAS))) {
            throw new DatoNoValido("fechaOperacion", "No puede ser de hace más de " + ANIOS_ATRAS + " años");
        }
        if (original != null && datos.diasPago() != null) {
            throw new DatoNoValido("diasPago", "Una rectificativa no lleva vencimiento: ajusta el saldo de la que corrige");
        }
        calcular(datos.lineas(), datos.retencion());
        if (original == null) {
            comprobarLineas(datos, datos.fechaOperacion() == null ? hoy : datos.fechaOperacion());
        } else {
            comprobarRectificativa(datos, original);
        }
        var cliente = original == null ? datos.clienteId() : original.getClienteId();
        if (!datos.tipo().llevaCliente() && cliente != null) {
            throw new DatoNoValido("clienteId", "Una factura simplificada va sin cliente");
        }
        var deHoy = cliente == null ? null
                : catalogo.cliente(cliente).orElseThrow(() -> new DatoNoValido("clienteId", "No existe ese cliente"));
        factura.ponerCliente(cliente, original == null || deHoy == null ? deHoy : original.destinatario(deHoy));
        cabe(() -> {
            factura.cambiar(datos.tipo(), serie, datos.fechaOperacion(), datos.diasPago(), datos.retencion(), datos.motivo(),
                    datos.lineas().stream().map(l -> Linea.de(empresaId, l.descripcion().strip(), l.calculo())).toList());
            return null;
        });
    }

    private void comprobarLineas(Datos datos, LocalDate dia) {
        for (int i = 0; i < datos.lineas().size(); i++) {
            var linea = datos.lineas().get(i);
            if (linea.cantidad().signum() <= 0) {
                throw new DatoNoValido("lineas[" + i + "].cantidad", "Tiene que ser mayor que cero");
            }
            if (!catalogo.ivaVigente(linea.tipoIva(), dia)) {
                throw new DatoNoValido("lineas[" + i + "].tipoIva", "No es un tipo de IVA vigente ese día");
            }
        }
    }

    /** Las diferencias usan los tipos de IVA y la retención de la original, y no pueden abonar más de lo facturado. */
    private void comprobarRectificativa(Datos datos, Factura original) {
        if (datos.retencion().compareTo(original.getRetencion()) != 0) {
            throw new DatoNoValido("retencion", "Tiene que ser la de la factura que corrige");
        }
        if (datos.motivo() == null || datos.motivo().isBlank()) {
            throw new DatoNoValido("motivo", "Escribe el motivo");
        }
        var deLaOriginal = original.totales().desgloses();
        for (int i = 0; i < datos.lineas().size(); i++) {
            var tipo = datos.lineas().get(i).tipoIva();
            if (deLaOriginal.stream().noneMatch(d -> d.tipoIva().compareTo(tipo) == 0)) {
                throw new DatoNoValido("lineas[" + i + "].tipoIva", "La factura que corrige no tiene ese tipo de IVA");
            }
        }
        for (var diferencia : calcular(datos.lineas(), datos.retencion()).desgloses()) {
            var facturado = deLaOriginal.stream().filter(d -> d.tipoIva().compareTo(diferencia.tipoIva()) == 0).findFirst().orElseThrow();
            if (facturado.base().mas(diferencia.base()).esNegativo()) {
                throw new DatoNoValido("lineas", "Abonas más de lo que se facturó al " + diferencia.tipoIva().toBigInteger() + " %");
            }
        }
    }

    private static <T> T cabe(Supplier<T> cuenta) {
        try {
            return cuenta.get();
        } catch (IllegalArgumentException e) {
            throw demasiadoGrande();
        }
    }

    private static DatoNoValido demasiadoGrande() {
        return new DatoNoValido("lineas", "El importe es demasiado grande");
    }

    static NoEncontrado noExiste() {
        return new NoEncontrado("No existe esa factura");
    }
}
