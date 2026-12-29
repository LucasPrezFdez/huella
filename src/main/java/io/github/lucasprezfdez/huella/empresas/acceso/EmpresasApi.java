package io.github.lucasprezfdez.huella.empresas.acceso;

import io.github.lucasprezfdez.huella.auditoria.Auditoria;
import io.github.lucasprezfdez.huella.comun.ValidadorNif;
import io.github.lucasprezfdez.huella.comun.bd.EmpresaActiva;
import io.github.lucasprezfdez.huella.comun.web.DatoNoValido;
import io.github.lucasprezfdez.huella.empresas.Empresa;
import io.github.lucasprezfdez.huella.empresas.EmpresaCreada;
import io.github.lucasprezfdez.huella.empresas.Empresas;
import io.github.lucasprezfdez.huella.empresas.Pertenencia;
import io.github.lucasprezfdez.huella.empresas.Pertenencias;
import io.github.lucasprezfdez.huella.empresas.Rol;
import io.github.lucasprezfdez.huella.empresas.Usuarios;
import io.github.lucasprezfdez.huella.empresas.sesion.UsuarioEnSesion;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Da de alta empresas. Es la única ruta de {@code /api/empresas} sin empresa, y por eso comprueba aquí quién puede. */
@RestController
class EmpresasApi {

    static final String RUTA = "/api/empresas";

    record NuevaEmpresa(
            @NotBlank(message = "Escribe el NIF") String nif,
            @NotBlank(message = "Escribe la razón social") @Size(max = 120, message = "Como mucho, 120 caracteres") String razonSocial,
            @NotBlank(message = "Escribe el domicilio") @Size(max = 200, message = "Como mucho, 200 caracteres") String domicilio,
            @NotBlank(message = "Escribe el código postal") @Pattern(regexp = "\\d{5}", message = "Son cinco cifras") String codigoPostal,
            @NotBlank(message = "Escribe el municipio") @Size(max = 80, message = "Como mucho, 80 caracteres") String municipio,
            boolean actividadMinorista) { }

    record EmpresaNueva(UUID id) { }

    private final Empresas empresas;
    private final Usuarios usuarios;
    private final Pertenencias pertenencias;
    private final ValidadorNif validador;
    private final Auditoria auditoria;
    private final ApplicationEventPublisher eventos;
    private final TransactionTemplate transaccion;

    EmpresasApi(Empresas empresas, Usuarios usuarios, Pertenencias pertenencias, ValidadorNif validador, Auditoria auditoria,
            ApplicationEventPublisher eventos, TransactionTemplate transaccion) {
        this.empresas = empresas;
        this.usuarios = usuarios;
        this.pertenencias = pertenencias;
        this.validador = validador;
        this.auditoria = auditoria;
        this.eventos = eventos;
        this.transaccion = transaccion;
    }

    /** Quien la crea la administra. Lo puede hacer quien ya administra otra: a los demás, el acceso se lo da alguien. */
    @PostMapping(RUTA)
    @ResponseStatus(HttpStatus.CREATED)
    public EmpresaNueva crear(@AuthenticationPrincipal UsuarioEnSesion quien, @Valid @RequestBody NuevaEmpresa datos) {
        if (pertenencias.deUsuario(quien.id()).stream().noneMatch(p -> p.getRol() == Rol.ADMINISTRADOR)) {
            throw new AccessDeniedException("No administra ninguna empresa");
        }
        var nif = validador.validar("nif", datos.nif());
        if (empresas.existsByNif(nif)) {
            throw new DatoNoValido("nif", "Ya hay una empresa con ese NIF");
        }
        var empresa = new Empresa(nif, datos.razonSocial().strip(), datos.domicilio().strip(), datos.codigoPostal(), datos.municipio().strip(),
                datos.actividadMinorista());
        // La empresa se fija antes de abrir la transacción: la auditoría y las series ya pasan por la RLS (ADR-004).
        return EmpresaActiva.en(empresa.getId(), () -> transaccion.execute(t -> {
            var guardada = empresas.saveAndFlush(empresa);
            pertenencias.save(new Pertenencia(usuarios.getReferenceById(quien.id()), guardada, Rol.ADMINISTRADOR));
            eventos.publishEvent(new EmpresaCreada(guardada.getId()));
            auditoria.anotar("Empresa creada", guardada.getRazonSocial());
            return new EmpresaNueva(guardada.getId());
        }));
    }
}
