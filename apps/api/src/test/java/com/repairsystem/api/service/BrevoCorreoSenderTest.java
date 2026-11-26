package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BrevoCorreoSenderTest {

    @Test
    void escapaComillasBarrasYSaltosDeLinea() {
        assertEquals("\"dijo \\\"hola\\\"\\nadiós\\\\fin\"", BrevoCorreoSender.texto("dijo \"hola\"\nadiós\\fin"));
    }

    @Test
    void escapaLosCaracteresDeControl() {
        assertEquals("\"a\\u0001b\\tc\"", BrevoCorreoSender.texto("a\u0001b\tc"));
    }

    @Test
    void conservaLasTildesYLaEnie() {
        assertEquals("\"Contraseña: código\"", BrevoCorreoSender.texto("Contraseña: código"));
    }

    @Test
    void armaElCuerpoQueEsperaBrevo() {
        String json = BrevoCorreoSender.cuerpoJson(
                "RepairSystem", "taller@correo.com", "ana@correo.com", "Tu código", "Código: 123456\nGracias");

        assertEquals(
                "{\"sender\":{\"name\":\"RepairSystem\",\"email\":\"taller@correo.com\"},"
                        + "\"to\":[{\"email\":\"ana@correo.com\"}],"
                        + "\"subject\":\"Tu código\",\"textContent\":\"Código: 123456\\nGracias\"}",
                json);
        assertTrue(!json.contains("\n"));
    }
}
