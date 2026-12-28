package io.github.lucasprezfdez.huella.prototipo;

import org.springframework.beans.factory.annotation.Autowired;

class NumeracionJpaTest extends NumeracionPrototipoTest {

    @Autowired
    NumeracionJpaTest(EmisorJpa emisor) {
        super(emisor, "set_config('huella.empresa_id'",
                "from cabeza_cadena",
                "from contador_serie",
                "insert into factura",
                "commit");
    }
}
