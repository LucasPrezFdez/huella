package io.github.lucasprezfdez.huella;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.context.annotation.Primary;

/** Marca la hora real hasta que un test la fija. Quien la fija la suelta al terminar. */
@TestComponent
@Primary
public class RelojDePrueba extends Clock {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private volatile Instant fijo;

    public void fijar(String fechaYHora) {
        fijo = LocalDateTime.parse(fechaYHora).atZone(MADRID).toInstant();
    }

    public void soltar() {
        fijo = null;
    }

    @Override
    public Instant instant() {
        return fijo == null ? Instant.now() : fijo;
    }

    @Override
    public ZoneId getZone() {
        return MADRID;
    }

    @Override
    public Clock withZone(ZoneId zona) {
        return Clock.fixed(instant(), zona);
    }
}
