package com.repairsystem.api.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class LimitadorPeticionesTest {

    private static final class RelojFalso extends Clock {
        Instant ahora = Instant.parse("2026-11-26T15:00:00Z");

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return ahora; }
    }

    private final RelojFalso reloj = new RelojFalso();
    private final LimitadorPeticiones limitador = new LimitadorPeticiones(3, Duration.ofMinutes(1), reloj);

    @Test
    void permiteHastaElMaximoYBloqueaElResto() {
        assertTrue(limitador.permitir("1.1.1.1"));
        assertTrue(limitador.permitir("1.1.1.1"));
        assertTrue(limitador.permitir("1.1.1.1"));
        assertFalse(limitador.permitir("1.1.1.1"));
        assertFalse(limitador.permitir("1.1.1.1"));
    }

    @Test
    void cadaDireccionTieneSuPropioConteo() {
        for (int i = 0; i < 3; i++) {
            limitador.permitir("1.1.1.1");
        }

        assertFalse(limitador.permitir("1.1.1.1"));
        assertTrue(limitador.permitir("2.2.2.2"));
    }

    @Test
    void alPasarLaVentanaSeReinicia() {
        for (int i = 0; i < 4; i++) {
            limitador.permitir("1.1.1.1");
        }
        assertFalse(limitador.permitir("1.1.1.1"));

        reloj.ahora = reloj.ahora.plusSeconds(61);

        assertTrue(limitador.permitir("1.1.1.1"));
    }

    @Test
    void unMaximoDeCeroDesactivaElLimite() {
        var libre = new LimitadorPeticiones(0, Duration.ofMinutes(1), reloj);

        for (int i = 0; i < 1000; i++) {
            assertTrue(libre.permitir("1.1.1.1"));
        }
    }

    @Test
    void laLimpiezaNoPierdeLosConteosVigentes() {
        var chico = new LimitadorPeticiones(1, Duration.ofMinutes(1), reloj, 5);
        for (int i = 0; i < 20; i++) {
            chico.permitir("viejo-" + i);
        }
        reloj.ahora = reloj.ahora.plusSeconds(61);
        chico.permitir("nuevo");

        assertFalse(chico.permitir("nuevo"));
    }
}
