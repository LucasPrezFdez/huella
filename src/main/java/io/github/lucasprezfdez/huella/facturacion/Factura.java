package io.github.lucasprezfdez.huella.facturacion;

import io.github.lucasprezfdez.huella.catalogo.Catalogo.DatosDeCliente;
import io.github.lucasprezfdez.huella.comun.Importe;
import io.github.lucasprezfdez.huella.comun.Nif;
import io.github.lucasprezfdez.huella.comun.web.OperacionNoPermitida;
import io.github.lucasprezfdez.huella.empresas.Empresa;
import io.github.lucasprezfdez.huella.facturacion.calculo.Totales;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Empieza como borrador. Al emitirla recibe número y fecha, copia los datos fiscales de ese día y ya no cambia. */
@Entity
public class Factura {

    public enum Estado {
        BORRADOR, DESCARTADA, EMITIDA, ANULADA
    }

    @Id
    private UUID id;
    private UUID empresaId;
    @Version
    private Integer version; // con un primitivo, Spring Data no distingue una factura nueva
    @Enumerated(EnumType.STRING)
    private Estado estado;
    @Enumerated(EnumType.STRING)
    private TipoFactura tipo;
    @ManyToOne
    @JoinColumn(name = "serie_id")
    private Serie serie;
    private UUID clienteId;
    private Instant creada;
    private LocalDate fechaOperacion;
    private Integer diasPago;
    private BigDecimal retencion;
    private UUID rectificadaId;
    private String motivo;

    private Importe base;
    private Importe cuota;
    private Importe total;
    private Importe importeRetencion;
    private Importe aPagar;

    private Integer anio;
    private Integer numero;
    private String numSerie;
    private LocalDate fechaExpedicion;
    private Nif emisorNif;
    private String emisorNombre;
    private String emisorDireccion;
    private Nif clienteNif;
    private String clienteNombre;
    private String clienteDireccion;

    @ElementCollection
    @CollectionTable(name = "linea_factura", joinColumns = @JoinColumn(name = "factura_id"))
    @OrderColumn(name = "orden")
    private List<Linea> lineas = new ArrayList<>();

    protected Factura() {
    }

    Factura(UUID empresaId, Instant creada, TipoFactura tipo, Factura rectificada) {
        this.id = UUID.randomUUID();
        this.empresaId = empresaId;
        this.creada = creada;
        this.estado = Estado.BORRADOR;
        this.tipo = tipo;
        this.rectificadaId = rectificada == null ? null : rectificada.id;
    }

    /** Sustituye el contenido del borrador y vuelve a calcular los totales. */
    void cambiar(TipoFactura tipo, Serie serie, LocalDate fechaOperacion, Integer diasPago, BigDecimal retencion, String motivo, List<Linea> lineas) {
        exigirBorrador();
        this.tipo = tipo;
        this.serie = serie;
        this.fechaOperacion = fechaOperacion;
        this.diasPago = diasPago;
        this.retencion = retencion;
        this.motivo = motivo;
        this.lineas.clear();
        this.lineas.addAll(lineas);
        var totales = totales();
        this.base = totales.base();
        this.cuota = totales.cuota();
        this.total = totales.total();
        this.importeRetencion = totales.retencion();
        this.aPagar = totales.aPagar();
    }

    void ponerCliente(UUID id, DatosDeCliente datos) {
        exigirBorrador();
        this.clienteId = id;
        this.clienteNif = datos == null ? null : datos.nif();
        this.clienteNombre = datos == null ? null : datos.nombre();
        this.clienteDireccion = datos == null ? null : datos.direccion();
    }

    /** A quien se le corrige: el mismo NIF que recibió la factura, con sus datos de hoy si la ficha sigue siendo la suya. */
    DatosDeCliente destinatario(DatosDeCliente deHoy) {
        return deHoy.nif().equals(clienteNif) ? deHoy : new DatosDeCliente(clienteNif, clienteNombre, clienteDireccion);
    }

    void descartar() {
        exigirBorrador();
        estado = Estado.DESCARTADA;
    }

    void emitir(Empresa emisor, LocalDate fecha, int numero) {
        exigirBorrador();
        this.estado = Estado.EMITIDA;
        this.fechaExpedicion = fecha;
        this.anio = fecha.getYear();
        this.numero = numero;
        this.numSerie = "%s-%d-%06d".formatted(serie.getCodigo(), anio, numero);
        this.emisorNif = emisor.getNif();
        this.emisorNombre = emisor.getRazonSocial();
        this.emisorDireccion = emisor.getDomicilio() + ", " + emisor.getCodigoPostal() + " " + emisor.getMunicipio();
    }

    void anular() {
        if (estado != Estado.EMITIDA) {
            throw new OperacionNoPermitida(estado == Estado.ANULADA ? "Esta factura ya está anulada" : "Solo se puede anular una factura emitida");
        }
        estado = Estado.ANULADA;
    }

    void exigirBorrador() {
        if (estado != Estado.BORRADOR) {
            throw new OperacionNoPermitida("Esta factura ya no es un borrador");
        }
    }

    void exigirVersion(int vista) {
        if (version != vista) {
            throw new OperacionNoPermitida("Alguien ha cambiado este borrador mientras lo tenías abierto. Vuelve a cargarlo.");
        }
    }

    Totales totales() {
        return Totales.calcular(lineas.stream().map(Linea::calculo).toList(), retencion);
    }

    public UUID getId() {
        return id;
    }

    public Integer getVersion() {
        return version;
    }

    public Estado getEstado() {
        return estado;
    }

    public TipoFactura getTipo() {
        return tipo;
    }

    Serie getSerie() {
        return serie;
    }

    UUID getClienteId() {
        return clienteId;
    }

    LocalDate getFechaOperacion() {
        return fechaOperacion;
    }

    Integer getDiasPago() {
        return diasPago;
    }

    /** Nulo si es un borrador o si no se acordó un plazo. */
    LocalDate getVencimiento() {
        return diasPago == null || fechaExpedicion == null ? null : fechaExpedicion.plusDays(diasPago);
    }

    BigDecimal getRetencion() {
        return retencion;
    }

    UUID getRectificadaId() {
        return rectificadaId;
    }

    String getMotivo() {
        return motivo;
    }

    Importe getBase() {
        return base;
    }

    Importe getCuota() {
        return cuota;
    }

    Importe getTotal() {
        return total;
    }

    Importe getImporteRetencion() {
        return importeRetencion;
    }

    Importe getAPagar() {
        return aPagar;
    }

    public String getNumSerie() {
        return numSerie;
    }

    LocalDate getFechaExpedicion() {
        return fechaExpedicion;
    }

    Nif getEmisorNif() {
        return emisorNif;
    }

    String getEmisorNombre() {
        return emisorNombre;
    }

    String getEmisorDireccion() {
        return emisorDireccion;
    }

    Nif getClienteNif() {
        return clienteNif;
    }

    String getClienteNombre() {
        return clienteNombre;
    }

    String getClienteDireccion() {
        return clienteDireccion;
    }

    List<Linea> getLineas() {
        return lineas;
    }
}
