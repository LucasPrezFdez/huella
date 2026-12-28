package io.github.lucasprezfdez.huella;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ContextConfiguration;

/** La aplicación entera contra PostgreSQL real. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(properties = {"huella.productor.nombre-razon=CERTIFICADO UNO TELEMATICAS", "huella.productor.nif=89890001K"})
@AutoConfigureMockMvc
@Import({Datos.class, Api.class, RelojDePrueba.class})
@ContextConfiguration(initializers = BaseCompartida.class)
public @interface TestDeAplicacion {
}
