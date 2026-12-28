package io.github.lucasprezfdez.huella.empresas;

import io.github.lucasprezfdez.huella.auditoria.Auditoria;
import io.github.lucasprezfdez.huella.comun.web.DatoNoValido;
import io.github.lucasprezfdez.huella.comun.web.NoEncontrado;
import io.github.lucasprezfdez.huella.comun.web.OperacionNoPermitida;
import io.github.lucasprezfdez.huella.comun.web.SoloAdministrador;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/empresas/{empresaId}/usuarios")
class UsuariosApi {

    record UsuarioVista(UUID id, String correo, String nombre, Rol rol) {

        static UsuarioVista de(Pertenencia p) {
            return new UsuarioVista(p.getUsuario().getId(), p.getUsuario().getCorreo(), p.getUsuario().getNombre(), p.getRol());
        }
    }

    record NuevoAcceso(@NotBlank(message = "Escribe el correo") String correo, @NotNull(message = "Elige un rol") Rol rol) { }

    record CambioDeRol(@NotNull(message = "Elige un rol") Rol rol) { }

    private final Empresas empresas;
    private final Usuarios usuarios;
    private final Pertenencias pertenencias;
    private final Auditoria auditoria;

    UsuariosApi(Empresas empresas, Usuarios usuarios, Pertenencias pertenencias, Auditoria auditoria) {
        this.empresas = empresas;
        this.usuarios = usuarios;
        this.pertenencias = pertenencias;
        this.auditoria = auditoria;
    }

    @GetMapping
    @SoloAdministrador
    @Transactional(readOnly = true)
    public List<UsuarioVista> listar(@PathVariable UUID empresaId) {
        return pertenencias.deEmpresa(empresaId).stream().map(UsuarioVista::de).toList();
    }

    @PostMapping
    @SoloAdministrador
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public UsuarioVista dar(@PathVariable UUID empresaId, @Valid @RequestBody NuevoAcceso nuevo) {
        var empresa = bloquear(empresaId);
        var usuario = usuarios.findByCorreo(Usuario.normalizar(nuevo.correo()))
                .orElseThrow(() -> new DatoNoValido("correo", "No hay ningún usuario con ese correo"));
        if (pertenencias.rolDe(usuario.getId(), empresaId).isPresent()) {
            throw new DatoNoValido("correo", "Ese usuario ya tiene acceso a esta empresa");
        }
        var pertenencia = pertenencias.save(new Pertenencia(usuario, empresa, nuevo.rol()));
        auditoria.anotar("Acceso concedido", usuario.getCorreo() + " como " + nuevo.rol());
        return UsuarioVista.de(pertenencia);
    }

    @PutMapping("/{usuarioId}")
    @SoloAdministrador
    @Transactional
    public UsuarioVista cambiarRol(@PathVariable UUID empresaId, @PathVariable UUID usuarioId, @Valid @RequestBody CambioDeRol cambio) {
        bloquear(empresaId);
        var pertenencia = buscar(empresaId, usuarioId);
        if (pertenencia.getRol() != cambio.rol()) {
            exigirOtroAdministrador(empresaId, pertenencia);
            auditoria.anotar("Rol cambiado", pertenencia.getUsuario().getCorreo() + ": " + pertenencia.getRol() + " → " + cambio.rol());
            pertenencia.cambiarRol(cambio.rol());
        }
        return UsuarioVista.de(pertenencia);
    }

    @DeleteMapping("/{usuarioId}")
    @SoloAdministrador
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void quitar(@PathVariable UUID empresaId, @PathVariable UUID usuarioId) {
        bloquear(empresaId);
        var pertenencia = buscar(empresaId, usuarioId);
        exigirOtroAdministrador(empresaId, pertenencia);
        auditoria.anotar("Acceso retirado", pertenencia.getUsuario().getCorreo());
        pertenencias.delete(pertenencia);
    }

    /** Los cambios de acceso de una empresa van de uno en uno: dos a la vez podrían dejarla sin Administrador. */
    private Empresa bloquear(UUID empresaId) {
        return empresas.bloquear(empresaId).orElseThrow(() -> new NoEncontrado("No existe esa empresa"));
    }

    private Pertenencia buscar(UUID empresaId, UUID usuarioId) {
        return pertenencias.findById(new Pertenencia.Id(usuarioId, empresaId))
                .orElseThrow(() -> new NoEncontrado("Ese usuario no tiene acceso a esta empresa"));
    }

    private void exigirOtroAdministrador(UUID empresaId, Pertenencia pertenencia) {
        if (pertenencia.getRol() == Rol.ADMINISTRADOR && pertenencias.contar(empresaId, Rol.ADMINISTRADOR) == 1) {
            throw new OperacionNoPermitida("La empresa se quedaría sin Administrador. Nombra a otro antes.");
        }
    }
}
