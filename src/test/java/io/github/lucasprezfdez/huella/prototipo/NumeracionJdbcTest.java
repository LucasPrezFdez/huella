package io.github.lucasprezfdez.huella.prototipo;

import org.springframework.beans.factory.annotation.Autowired;

class NumeracionJdbcTest extends NumeracionPrototipoTest {

    @Autowired
    NumeracionJdbcTest(EmisorJdbc emisor) {
        super(emisor, "set_config('huella.empresa_id'",
                "for update",
                "insert into contador_serie",
                "insert into factura",
                "commit");
    }
}
