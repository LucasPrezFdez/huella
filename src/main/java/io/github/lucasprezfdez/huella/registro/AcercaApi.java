package io.github.lucasprezfdez.huella.registro;

import java.security.Principal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lo que enseña la página «Acerca de huella» (ADR-012). Se ve sin haber entrado, salvo quién es el productor. */
@RestController
class AcercaApi {

    record ProductorVista(String nombre, String identificador) { }

    /** {@code demo}: solo admite los NIF de ejemplo de la AEAT. {@code conEjemplos}: tiene los usuarios de {@code DatosDeEjemplo}. */
    record AcercaVista(boolean demo, boolean conEjemplos, String sistema, String idSistema, String version, String soloVerifactu, String multiOt,
            ProductorVista productor) { }

    private final Productor productor;
    private final String version;
    private final boolean demo;
    private final boolean conEjemplos;

    AcercaApi(Productor productor, BuildProperties build, @Value("${huella.solo-nif-de-ejemplo:false}") boolean demo, Environment entorno) {
        this.productor = productor;
        this.version = build.getVersion();
        this.demo = demo;
        this.conEjemplos = entorno.matchesProfiles("ejemplo");
    }

    @GetMapping("/api/acerca")
    public AcercaVista ver(Principal usuario) {
        return new AcercaVista(demo, conEjemplos, SistemaInformatico.NOMBRE, SistemaInformatico.ID, version, SistemaInformatico.SOLO_VERIFACTU,
                SistemaInformatico.MULTI_OT, usuario == null ? null : vista());
    }

    private ProductorVista vista() {
        return new ProductorVista(productor.nombreRazon(), productor.nif() == null ? productor.idOtro().id() : productor.nif().valor());
    }
}
