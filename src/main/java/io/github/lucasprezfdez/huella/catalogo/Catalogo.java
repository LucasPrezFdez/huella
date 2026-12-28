package io.github.lucasprezfdez.huella.catalogo;

import io.github.lucasprezfdez.huella.comun.Nif;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lo que la facturación necesita del catálogo. */
@Service
@Transactional(readOnly = true)
public class Catalogo {

    public record DatosDeCliente(Nif nif, String nombre, String direccion) { }

    private final Clientes clientes;
    private final TiposIva tipos;

    Catalogo(Clientes clientes, TiposIva tipos) {
        this.clientes = clientes;
        this.tipos = tipos;
    }

    public Optional<DatosDeCliente> cliente(UUID id) {
        return clientes.findById(id).map(c -> new DatosDeCliente(c.getNif(), c.getNombre(),
                c.getDomicilio() + ", " + c.getCodigoPostal() + " " + c.getMunicipio()));
    }

    public boolean ivaVigente(BigDecimal porcentaje, LocalDate dia) {
        return tipos.vigentes(dia).stream().anyMatch(t -> t.getPorcentaje().compareTo(porcentaje) == 0);
    }
}
