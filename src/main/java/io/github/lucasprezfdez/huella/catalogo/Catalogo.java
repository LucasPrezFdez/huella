package io.github.lucasprezfdez.huella.catalogo;

import io.github.lucasprezfdez.huella.comun.Nif;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lo que los demás módulos necesitan del catálogo. */
@Service
@Transactional(readOnly = true)
public class Catalogo {

    public record DatosDeCliente(Nif nif, String nombre, String direccion) { }

    private final Clientes clientes;
    private final Productos productos;
    private final TiposIva tipos;

    Catalogo(Clientes clientes, Productos productos, TiposIva tipos) {
        this.clientes = clientes;
        this.productos = productos;
        this.tipos = tipos;
    }

    public Optional<DatosDeCliente> cliente(UUID id) {
        return clientes.findById(id).map(c -> new DatosDeCliente(c.getNif(), c.getNombre(),
                c.getDomicilio() + ", " + c.getCodigoPostal() + " " + c.getMunicipio()));
    }

    @Transactional
    public UUID nuevoCliente(UUID empresaId, Nif nif, String nombre, String domicilio, String codigoPostal, String municipio) {
        var cliente = new Cliente(empresaId);
        cliente.cambiar(nif, nombre, domicilio, codigoPostal, municipio);
        return clientes.save(cliente).getId();
    }

    @Transactional
    public UUID nuevoProducto(UUID empresaId, String nombre, BigDecimal precio, String claseIva) {
        var producto = new Producto(empresaId);
        producto.cambiar(nombre, precio, TipoIva.Clase.valueOf(claseIva));
        return productos.save(producto).getId();
    }

    public boolean ivaVigente(BigDecimal porcentaje, LocalDate dia) {
        return tipos.vigentes(dia).stream().anyMatch(t -> t.getPorcentaje().compareTo(porcentaje) == 0);
    }
}
