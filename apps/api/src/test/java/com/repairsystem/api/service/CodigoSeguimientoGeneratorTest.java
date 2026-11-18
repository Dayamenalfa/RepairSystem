package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CodigoSeguimientoGeneratorTest {

    private final CodigoSeguimientoGenerator generador = new CodigoSeguimientoGenerator();

    @Test
    void generaCodigosDeLaLongitudEsperadaConElAlfabetoPermitido() {
        for (int i = 0; i < 200; i++) {
            String codigo = generador.generar();
            assertEquals(CodigoSeguimientoGenerator.LONGITUD, codigo.length());
            assertTrue(codigo.chars().allMatch(c -> CodigoSeguimientoGenerator.ALFABETO.indexOf(c) >= 0), codigo);
        }
    }

    @Test
    void noEvitaLosCaracteresQueSeConfunden() {
        assertTrue(CodigoSeguimientoGenerator.ALFABETO.chars().noneMatch(c -> "0O1IL".indexOf(c) >= 0));
    }

    @Test
    void losCodigosNoSeRepitenEnLaPractica() {
        Set<String> vistos = new HashSet<>();
        for (int i = 0; i < 2000; i++) {
            assertTrue(vistos.add(generador.generar()));
        }
    }
}
