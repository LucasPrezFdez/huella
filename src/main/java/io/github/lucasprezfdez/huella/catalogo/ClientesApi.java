package io.github.lucasprezfdez.huella.catalogo;

import io.github.lucasprezfdez.huella.auditoria.Auditoria;
import io.github.lucasprezfdez.huella.comun.ValidadorNif;
import io.github.lucasprezfdez.huella.comun.web.DatoNoValido;
import io.github.lucasprezfdez.huella.comun.web.NoEncontrado;
import io.github.lucasprezfdez.huella.comun.web.Pagina;
import io.github.lucasprezfdez.huella.empresas.Empresas;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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
@RequestMapping("/api/empresas/{empresaId}/clientes")
class ClientesApi {

    record ClienteVista(UUID id, String nif, String nombre, String domicilio, String codigoPostal, String municipio) {

        static ClienteVista de(Cliente c) {
            return new ClienteVista(c.getId(), c.getNif().valor(), c.getNombre(), c.getDomicilio(), c.getCodigoPostal(), c.getMunicipio());
        }
    }

    record DatosCliente(
            @NotBlank(message = "Escribe el NIF") String nif,
            @NotBlank(message = "Escribe el nombre") @Size(max = 120, message = "Como mucho, 120 caracteres") String nombre,
            @NotBlank(message = "Escribe el domicilio") @Size(max = 200, message = "Como mucho, 200 caracteres") String domicilio,
            @NotBlank(message = "Escribe el código postal") @Pattern(regexp = "\\d{5}", message = "Son cinco cifras") String codigoPostal,
            @NotBlank(message = "Escribe el municipio") @Size(max = 80, message = "Como mucho, 80 caracteres") String municipio) { }

    private final Clientes clientes;
    private final Empresas empresas;
    private final ValidadorNif validador;
    private final Auditoria auditoria;

    ClientesApi(Clientes clientes, Empresas empresas, ValidadorNif validador, Auditoria auditoria) {
        this.clientes = clientes;
        this.empresas = empresas;
        this.validador = validador;
        this.auditoria = auditoria;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public Pagina<ClienteVista> listar(@PathVariable UUID empresaId, @RequestParam(defaultValue = "") String texto, Pageable pagina) {
        return Pagina.de(clientes.buscar(texto, Pagina.sinOrden(pagina)), ClienteVista::de);
    }

    @GetMapping("/{clienteId}")
    @Transactional(readOnly = true)
    public ClienteVista ver(@PathVariable UUID empresaId, @PathVariable UUID clienteId) {
        return ClienteVista.de(encontrar(clienteId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ClienteVista crear(@PathVariable UUID empresaId, @Valid @RequestBody DatosCliente datos) {
        var cliente = guardar(empresaId, new Cliente(empresaId), datos);
        auditoria.anotar("Cliente creado", cliente.getNombre());
        return ClienteVista.de(cliente);
    }

    @PutMapping("/{clienteId}")
    @Transactional
    public ClienteVista cambiar(@PathVariable UUID empresaId, @PathVariable UUID clienteId, @Valid @RequestBody DatosCliente datos) {
        var cliente = guardar(empresaId, encontrar(clienteId), datos);
        auditoria.anotar("Cliente cambiado", cliente.getNombre());
        return ClienteVista.de(cliente);
    }

    private Cliente guardar(UUID empresaId, Cliente cliente, DatosCliente datos) {
        var nif = validador.validar("nif", datos.nif());
        if (empresas.getReferenceById(empresaId).getNif().equals(nif)) {
            throw new DatoNoValido("nif", "Es el NIF de tu empresa: no puedes facturarte a ti");
        }
        if (clientes.findByNif(nif).filter(otro -> !otro.getId().equals(cliente.getId())).isPresent()) {
            throw new DatoNoValido("nif", "Ya tienes un cliente con ese NIF");
        }
        cliente.cambiar(nif, datos.nombre().strip(), datos.domicilio().strip(), datos.codigoPostal(), datos.municipio().strip());
        return clientes.save(cliente);
    }

    private Cliente encontrar(UUID id) {
        return clientes.findById(id).orElseThrow(() -> new NoEncontrado("No existe ese cliente"));
    }
}
