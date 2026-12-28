package io.github.lucasprezfdez.huella.empresas;

import io.github.lucasprezfdez.huella.auditoria.Auditoria;
import io.github.lucasprezfdez.huella.comun.web.NoEncontrado;
import io.github.lucasprezfdez.huella.comun.web.SoloAdministrador;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/empresas/{empresaId}")
class EmpresaApi {

    record EmpresaVista(UUID id, String nif, String razonSocial, String domicilio, String codigoPostal, String municipio,
            String numeroInstalacion) {

        static EmpresaVista de(Empresa e) {
            return new EmpresaVista(e.getId(), e.getNif().valor(), e.getRazonSocial(), e.getDomicilio(), e.getCodigoPostal(), e.getMunicipio(),
                    e.getNumeroInstalacion());
        }
    }

    record DatosFiscales(
            @NotBlank(message = "Escribe la razón social") @Size(max = 120, message = "Como mucho, 120 caracteres") String razonSocial,
            @NotBlank(message = "Escribe el domicilio") @Size(max = 200, message = "Como mucho, 200 caracteres") String domicilio,
            @NotBlank(message = "Escribe el código postal") @Pattern(regexp = "\\d{5}", message = "Son cinco cifras") String codigoPostal,
            @NotBlank(message = "Escribe el municipio") @Size(max = 80, message = "Como mucho, 80 caracteres") String municipio) { }

    private final Empresas empresas;
    private final Auditoria auditoria;

    EmpresaApi(Empresas empresas, Auditoria auditoria) {
        this.empresas = empresas;
        this.auditoria = auditoria;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public EmpresaVista ver(@PathVariable UUID empresaId) {
        return EmpresaVista.de(buscar(empresaId));
    }

    @PutMapping
    @SoloAdministrador
    @Transactional
    public EmpresaVista cambiar(@PathVariable UUID empresaId, @Valid @RequestBody DatosFiscales datos) {
        var empresa = buscar(empresaId);
        var cambios = new ArrayList<String>();
        anotar(cambios, "razón social", empresa.getRazonSocial(), datos.razonSocial());
        anotar(cambios, "domicilio", empresa.getDomicilio(), datos.domicilio());
        anotar(cambios, "código postal", empresa.getCodigoPostal(), datos.codigoPostal());
        anotar(cambios, "municipio", empresa.getMunicipio(), datos.municipio());
        if (!cambios.isEmpty()) {
            empresa.cambiarDatos(datos.razonSocial(), datos.domicilio(), datos.codigoPostal(), datos.municipio());
            auditoria.anotar("Datos fiscales cambiados", String.join("; ", cambios));
        }
        return EmpresaVista.de(empresa);
    }

    private static void anotar(List<String> cambios, String campo, String antes, String ahora) {
        if (!antes.equals(ahora)) {
            cambios.add(campo + ": «" + antes + "» → «" + ahora + "»");
        }
    }

    private Empresa buscar(UUID id) {
        return empresas.findById(id).orElseThrow(() -> new NoEncontrado("No existe esa empresa"));
    }
}
