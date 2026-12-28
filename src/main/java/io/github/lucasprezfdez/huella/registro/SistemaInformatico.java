package io.github.lucasprezfdez.huella.registro;

import io.github.lucasprezfdez.huella.empresas.Empresas;
import java.util.UUID;
import org.springframework.boot.info.BuildProperties;
import org.springframework.stereotype.Component;

/** El bloque que identifica al programa en cada registro (ADR-012 y ADR-013). */
@Component
class SistemaInformatico {

    static final String NOMBRE = "huella";
    static final String ID = "HU";
    static final String SOLO_VERIFACTU = "S";
    static final String MULTI_OT = "S";

    record Bloque(Productor productor, String version, String numeroInstalacion, boolean variasEmpresas) { }

    private final Productor productor;
    private final String version;
    private final Empresas empresas;

    SistemaInformatico(Productor productor, BuildProperties build, Empresas empresas) {
        this.productor = productor;
        this.version = build.getVersion();
        this.empresas = empresas;
    }

    Bloque para(UUID empresa) {
        return new Bloque(productor, version, empresas.findById(empresa).orElseThrow().getNumeroInstalacion(), empresas.count() > 1);
    }
}
