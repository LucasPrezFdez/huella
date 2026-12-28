package io.github.lucasprezfdez.huella.comun;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class Reloj {

    /** La fecha de expedición es la de España, esté donde esté el servidor (ADR-005). */
    @Bean
    Clock clock() {
        return Clock.system(ZoneId.of("Europe/Madrid"));
    }
}
