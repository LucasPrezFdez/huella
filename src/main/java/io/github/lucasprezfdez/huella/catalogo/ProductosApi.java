package io.github.lucasprezfdez.huella.catalogo;

import io.github.lucasprezfdez.huella.auditoria.Auditoria;
import io.github.lucasprezfdez.huella.comun.Decimales;
import io.github.lucasprezfdez.huella.comun.web.NoEncontrado;
import io.github.lucasprezfdez.huella.comun.web.Pagina;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/empresas/{empresaId}")
class ProductosApi {

    record ProductoVista(UUID id, String nombre, String precio, TipoIva.Clase claseIva) {

        static ProductoVista de(Producto p) {
            return new ProductoVista(p.getId(), p.getNombre(), Decimales.texto(p.getPrecio()), p.getClaseIva());
        }
    }

    record TipoIvaVista(TipoIva.Clase clase, String porcentaje) { }

    record DatosProducto(
            @NotBlank(message = "Escribe el nombre") @Size(max = 250, message = "Como mucho, 250 caracteres") String nombre,
            @NotNull(message = "Escribe el precio") @PositiveOrZero(message = "No puede ser negativo")
            @Digits(integer = 9, fraction = 6, message = "Como mucho, 6 decimales") BigDecimal precio,
            @NotNull(message = "Elige el IVA") TipoIva.Clase claseIva) { }

    private final Productos productos;
    private final TiposIva tipos;
    private final Auditoria auditoria;
    private final Clock reloj;

    ProductosApi(Productos productos, TiposIva tipos, Auditoria auditoria, Clock reloj) {
        this.productos = productos;
        this.tipos = tipos;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    /** Los tipos de IVA vigentes un día. Sin fecha, hoy. */
    @GetMapping("/tipos-iva")
    @Transactional(readOnly = true)
    public List<TipoIvaVista> tiposDeIva(@PathVariable UUID empresaId, @RequestParam(required = false) LocalDate dia) {
        return tipos.vigentes(dia == null ? LocalDate.now(reloj) : dia).stream()
                .map(t -> new TipoIvaVista(t.getClase(), t.getPorcentaje().toPlainString())).toList();
    }

    @GetMapping("/productos")
    @Transactional(readOnly = true)
    public Pagina<ProductoVista> listar(@PathVariable UUID empresaId, @RequestParam(defaultValue = "") String texto, Pageable pagina) {
        return Pagina.de(productos.buscar(texto, Pagina.sinOrden(pagina)), ProductoVista::de);
    }

    @GetMapping("/productos/{productoId}")
    @Transactional(readOnly = true)
    public ProductoVista ver(@PathVariable UUID empresaId, @PathVariable UUID productoId) {
        return ProductoVista.de(encontrar(productoId));
    }

    @PostMapping("/productos")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ProductoVista crear(@PathVariable UUID empresaId, @Valid @RequestBody DatosProducto datos) {
        var producto = new Producto(empresaId);
        producto.cambiar(datos.nombre().strip(), datos.precio(), datos.claseIva());
        auditoria.anotar("Producto creado", producto.getNombre());
        return ProductoVista.de(productos.save(producto));
    }

    @PutMapping("/productos/{productoId}")
    @Transactional
    public ProductoVista cambiar(@PathVariable UUID empresaId, @PathVariable UUID productoId, @Valid @RequestBody DatosProducto datos) {
        var producto = encontrar(productoId);
        producto.cambiar(datos.nombre().strip(), datos.precio(), datos.claseIva());
        auditoria.anotar("Producto cambiado", producto.getNombre());
        return ProductoVista.de(producto);
    }

    private Producto encontrar(UUID id) {
        return productos.findById(id).orElseThrow(() -> new NoEncontrado("No existe ese producto"));
    }
}
