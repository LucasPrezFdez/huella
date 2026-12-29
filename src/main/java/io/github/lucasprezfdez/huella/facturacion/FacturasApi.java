package io.github.lucasprezfdez.huella.facturacion;

import io.github.lucasprezfdez.huella.comun.Decimales;
import io.github.lucasprezfdez.huella.comun.Importe;
import io.github.lucasprezfdez.huella.comun.Nif;
import io.github.lucasprezfdez.huella.comun.web.DatoNoValido;
import io.github.lucasprezfdez.huella.comun.web.Pagina;
import io.github.lucasprezfdez.huella.facturacion.Borradores.Datos;
import io.github.lucasprezfdez.huella.facturacion.Borradores.DatosLinea;
import io.github.lucasprezfdez.huella.facturacion.calculo.Totales;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.JpaSort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/empresas/{empresaId}/facturas")
class FacturasApi {

    private static final Set<BigDecimal> RETENCIONES = Set.of(BigDecimal.ZERO, BigDecimal.valueOf(7), BigDecimal.valueOf(15));

    enum FiltroDeCobro {
        PENDIENTE, VENCIDA, COBRADA
    }

    /** Con el mismo valor, primero la más reciente. */
    enum Orden {
        RECIENTES(Sort.unsorted()),
        VENCIMIENTO(JpaSort.unsafe("s.vencimiento")),
        IMPORTE(Sort.by(Sort.Direction.DESC, "total")),
        CLIENTE(Sort.by("clienteNombre"));

        private final Sort sort;

        Orden(Sort primero) {
            this.sort = primero.and(Sort.by(Sort.Direction.DESC, "creada")).and(Sort.by("id"));
        }
    }

    record NuevaLinea(
            @NotBlank(message = "Escribe la descripción") @Size(max = 250, message = "Como mucho, 250 caracteres") String descripcion,
            @NotNull(message = "Escribe la cantidad") @Digits(integer = 9, fraction = 3, message = "Como mucho, 3 decimales") BigDecimal cantidad,
            @NotNull(message = "Escribe el precio") @PositiveOrZero(message = "No puede ser negativo")
            @Digits(integer = 9, fraction = 6, message = "Como mucho, 6 decimales") BigDecimal precio,
            @NotNull(message = "Escribe el descuento, o 0") @PositiveOrZero(message = "No puede ser negativo")
            @DecimalMax(value = "100", message = "No puede pasar de 100") @Digits(integer = 3, fraction = 2, message = "Como mucho, 2 decimales") BigDecimal descuento,
            @NotNull(message = "Elige el IVA") @Digits(integer = 2, fraction = 2, message = "Elige el IVA") BigDecimal tipoIva) {

        DatosLinea datos() {
            return new DatosLinea(descripcion, cantidad, precio, descuento, tipoIva);
        }
    }

    record DatosFactura(
            @NotNull(message = "Elige el tipo") TipoFactura tipo,
            @NotNull(message = "Elige la serie") UUID serieId,
            UUID clienteId,
            LocalDate fechaOperacion,
            @Min(value = 0, message = "Entre 0 y 365 días") @Max(value = 365, message = "Entre 0 y 365 días") Integer diasPago,
            @NotNull(message = "Elige la retención") BigDecimal retencion,
            @Size(max = 250, message = "Como mucho, 250 caracteres") String motivo,
            @NotNull(message = "Faltan las líneas") @Size(max = 200, message = "Como mucho, 200 líneas") List<@Valid @NotNull NuevaLinea> lineas,
            Integer version) {

        Datos datos() {
            return new Datos(tipo, serieId, clienteId, fechaOperacion, diasPago, retencionValida(retencion), motivo,
                    lineas.stream().map(NuevaLinea::datos).toList());
        }
    }

    record Cuenta(
            @NotNull(message = "Elige la retención") BigDecimal retencion,
            @NotNull(message = "Faltan las líneas") @Size(max = 200, message = "Como mucho, 200 líneas") List<@Valid @NotNull LineaDeCuenta> lineas) { }

    record LineaDeCuenta(
            @NotNull @Digits(integer = 9, fraction = 3) BigDecimal cantidad,
            @NotNull @Digits(integer = 9, fraction = 6) BigDecimal precio,
            @NotNull @Digits(integer = 3, fraction = 2) BigDecimal descuento,
            @NotNull @Digits(integer = 2, fraction = 2) BigDecimal tipoIva) { }

    record VersionVista(@NotNull(message = "Falta la versión") Integer version) { }

    record NuevaRectificativa(
            @NotNull(message = "Elige el tipo") TipoFactura tipo,
            @NotNull(message = "Elige la serie") UUID serieId,
            @NotBlank(message = "Escribe el motivo") @Size(max = 250, message = "Como mucho, 250 caracteres") String motivo) { }

    record DesgloseVista(String tipoIva, Importe base, Importe cuota) { }

    record TotalesVista(List<Importe> lineas, List<DesgloseVista> desgloses, Importe base, Importe cuota, Importe total,
            Importe retencion, Importe aPagar) {

        static TotalesVista de(List<Importe> lineas, Totales t) {
            var desgloses = t.desgloses().stream().map(d -> new DesgloseVista(d.tipoIva().toPlainString(), d.base(), d.cuota())).toList();
            return new TotalesVista(lineas, desgloses, t.base(), t.cuota(), t.total(), t.retencion(), t.aPagar());
        }
    }

    record LineaVista(String descripcion, String cantidad, String precio, String descuento, String tipoIva, Importe importe) {

        static LineaVista de(Linea l) {
            return new LineaVista(l.descripcion(), Decimales.texto(l.cantidad()), Decimales.texto(l.precio()),
                    Decimales.texto(l.descuento()), l.tipoIva().toPlainString(), l.importe());
        }
    }

    record Parte(String nif, String nombre, String direccion) {

        static Parte de(Nif nif, String nombre, String direccion) {
            return nif == null ? null : new Parte(nif.valor(), nombre, direccion);
        }
    }

    record Referencia(UUID id, String numero, Factura.Estado estado) {

        static Referencia de(Factura f) {
            return new Referencia(f.getId(), f.getNumSerie(), f.getEstado());
        }
    }

    /** {@code cobro} y {@code pendiente} solo salen en las facturas que se cobran. */
    record FacturaResumen(UUID id, Factura.Estado estado, TipoFactura tipo, String numero, LocalDate fechaExpedicion, String serie,
            String cliente, Importe total, Importe aPagar, LocalDate vencimiento, Saldo.Estado cobro, Importe pendiente) {

        static FacturaResumen de(Factura f, Saldo saldo, LocalDate hoy) {
            return new FacturaResumen(f.getId(), f.getEstado(), f.getTipo(), f.getNumSerie(), f.getFechaExpedicion(),
                    f.getSerie().getCodigo(), f.getClienteNombre(), f.getTotal(), f.getAPagar(), f.getVencimiento(),
                    saldo == null ? null : saldo.estado(hoy), saldo == null ? null : new Importe(saldo.getPendiente()));
        }
    }

    record FacturaVista(UUID id, int version, Factura.Estado estado, TipoFactura tipo, UUID serieId, String serie, String numero,
            LocalDate fechaExpedicion, LocalDate fechaOperacion, Integer diasPago, LocalDate vencimiento, UUID clienteId, Parte cliente, Parte emisor, String retencion,
            String motivo, Referencia rectifica, Referencia rectificativa, List<LineaVista> lineas, TotalesVista totales) { }

    /** {@code total}: lo emitido. {@code vencido} forma parte de {@code pendiente}. */
    record SumasVista(long facturas, Importe total, Importe pendiente, Importe vencido) { }

    record SaldoDeCliente(UUID clienteId, Importe pendiente, Importe vencido) { }

    private final Facturas facturas;
    private final Borradores borradores;
    private final Emision emision;
    private final Saldos saldos;
    private final Clock reloj;

    FacturasApi(Facturas facturas, Borradores borradores, Emision emision, Saldos saldos, Clock reloj) {
        this.facturas = facturas;
        this.borradores = borradores;
        this.emision = emision;
        this.saldos = saldos;
        this.reloj = reloj;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public Pagina<FacturaResumen> listar(@PathVariable UUID empresaId, @RequestParam(required = false) Factura.Estado estado,
            @RequestParam(defaultValue = "") String texto, @RequestParam(required = false) FiltroDeCobro cobro,
            @RequestParam(required = false) UUID clienteId, @RequestParam(required = false) LocalDate desde, @RequestParam(required = false) LocalDate hasta,
            @RequestParam(defaultValue = "RECIENTES") Orden orden, Pageable pagina) {
        var hoy = LocalDate.now(reloj);
        var encontradas = facturas.buscar(estado, texto, cobro == null ? "" : cobro.name(), clienteId, desde, hasta, hoy,
                PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(), orden.sort));
        var suyos = saldos.findAllById(encontradas.map(Factura::getId).toList()).stream().collect(Collectors.toMap(Saldo::getFacturaId, s -> s));
        return Pagina.de(encontradas, f -> FacturaResumen.de(f, suyos.get(f.getId()), hoy));
    }

    /** Las sumas de todo lo que cumple los filtros, no solo de una página. */
    @GetMapping("/sumas")
    @Transactional(readOnly = true)
    public SumasVista sumar(@PathVariable UUID empresaId, @RequestParam(required = false) Factura.Estado estado,
            @RequestParam(defaultValue = "") String texto, @RequestParam(required = false) FiltroDeCobro cobro,
            @RequestParam(required = false) UUID clienteId, @RequestParam(required = false) LocalDate desde, @RequestParam(required = false) LocalDate hasta) {
        var s = facturas.sumar(estado, texto, cobro == null ? "" : cobro.name(), clienteId, desde, hasta, LocalDate.now(reloj));
        return new SumasVista(s.facturas(), new Importe(s.total()), new Importe(s.pendiente()), new Importe(s.vencido()));
    }

    /** Solo los clientes con algo pendiente. */
    @GetMapping("/saldos-por-cliente")
    @Transactional(readOnly = true)
    public List<SaldoDeCliente> saldosPorCliente(@PathVariable UUID empresaId) {
        return facturas.saldosPorCliente(LocalDate.now(reloj)).stream()
                .map(s -> new SaldoDeCliente(s.clienteId(), new Importe(s.pendiente()), new Importe(s.vencido()))).toList();
    }

    @GetMapping("/{facturaId}")
    @Transactional(readOnly = true)
    public FacturaVista ver(@PathVariable UUID empresaId, @PathVariable UUID facturaId) {
        return vista(facturas.findById(facturaId).orElseThrow(Borradores::noExiste));
    }

    @GetMapping("/{facturaId}/pdf")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> pdf(@PathVariable UUID empresaId, @PathVariable UUID facturaId) {
        var factura = facturas.findById(facturaId).orElseThrow(Borradores::noExiste);
        var rectificada = factura.getRectificadaId() == null ? null : facturas.findById(factura.getRectificadaId()).orElseThrow();
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(factura.getNumSerie() + ".pdf").build().toString())
                .body(PdfDeFactura.de(factura, rectificada));
    }

    /** Calcula los totales sin guardar nada. */
    @PostMapping("/calcular")
    public TotalesVista calcular(@PathVariable UUID empresaId, @Valid @RequestBody Cuenta cuenta) {
        var lineas = cuenta.lineas().stream()
                .map(l -> new DatosLinea("", l.cantidad(), l.precio(), l.descuento(), l.tipoIva())).toList();
        var totales = Borradores.calcular(lineas, retencionValida(cuenta.retencion()));
        return TotalesVista.de(lineas.stream().map(l -> l.calculo().importe()).toList(), totales);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public FacturaVista crear(@PathVariable UUID empresaId, @Valid @RequestBody DatosFactura datos) {
        return vista(borradores.crear(empresaId, datos.datos()));
    }

    @PutMapping("/{facturaId}")
    @Transactional
    public FacturaVista cambiar(@PathVariable UUID empresaId, @PathVariable UUID facturaId, @Valid @RequestBody DatosFactura datos) {
        if (datos.version() == null) {
            throw new DatoNoValido("version", "Falta la versión");
        }
        return vista(borradores.cambiar(empresaId, facturaId, datos.version(), datos.datos()));
    }

    @PostMapping("/{facturaId}/descartar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void descartar(@PathVariable UUID empresaId, @PathVariable UUID facturaId, @Valid @RequestBody VersionVista vista) {
        borradores.descartar(facturaId, vista.version());
    }

    @PostMapping("/{facturaId}/emitir")
    public FacturaResumen emitir(@PathVariable UUID empresaId, @PathVariable UUID facturaId, @Valid @RequestBody VersionVista vista) {
        return resumen(emision.emitir(empresaId, facturaId, vista.version()));
    }

    @PostMapping("/{facturaId}/anular")
    public FacturaResumen anular(@PathVariable UUID empresaId, @PathVariable UUID facturaId) {
        return resumen(emision.anular(facturaId));
    }

    @PostMapping("/{facturaId}/rectificar")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public FacturaVista rectificar(@PathVariable UUID empresaId, @PathVariable UUID facturaId, @Valid @RequestBody NuevaRectificativa nueva) {
        return vista(borradores.rectificar(empresaId, facturaId, nueva.tipo(), nueva.serieId(), nueva.motivo()));
    }

    private FacturaResumen resumen(Factura f) {
        return FacturaResumen.de(f, saldos.findById(f.getId()).orElse(null), LocalDate.now(reloj));
    }

    private FacturaVista vista(Factura f) {
        var rectifica = f.getRectificadaId() == null ? null : Referencia.de(facturas.findById(f.getRectificadaId()).orElseThrow());
        var rectificativa = facturas.rectificativaDe(f.getId()).map(Referencia::de).orElse(null);
        return new FacturaVista(f.getId(), f.getVersion(), f.getEstado(), f.getTipo(), f.getSerie().getId(), f.getSerie().getCodigo(),
                f.getNumSerie(), f.getFechaExpedicion(), f.getFechaOperacion(), f.getDiasPago(), f.getVencimiento(), f.getClienteId(),
                Parte.de(f.getClienteNif(), f.getClienteNombre(), f.getClienteDireccion()),
                Parte.de(f.getEmisorNif(), f.getEmisorNombre(), f.getEmisorDireccion()), Decimales.texto(f.getRetencion()),
                f.getMotivo(), rectifica, rectificativa, f.getLineas().stream().map(LineaVista::de).toList(),
                TotalesVista.de(f.getLineas().stream().map(Linea::importe).toList(), f.totales()));
    }

    private static BigDecimal retencionValida(BigDecimal valor) {
        return RETENCIONES.stream().filter(r -> r.compareTo(valor) == 0).findFirst()
                .orElseThrow(() -> new DatoNoValido("retencion", "Solo puede ser 0, 7 o 15"));
    }
}
