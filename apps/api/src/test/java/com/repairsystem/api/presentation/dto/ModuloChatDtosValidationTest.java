package com.repairsystem.api.presentation.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.repairsystem.api.presentation.dto.ChatDtos.AbrirConversacionRequest;
import com.repairsystem.api.presentation.dto.ChatDtos.EnviarMensajeRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

class ModuloChatDtosValidationTest {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void aceptaUnMensajeNormal() {
        assertTrue(validador.validate(new EnviarMensajeRequest("Hola, ¿cómo va mi equipo?")).isEmpty());
    }

    @Test
    void rechazaUnMensajeVacioOSoloEspacios() {
        assertEquals(1, validador.validate(new EnviarMensajeRequest(null)).size());
        assertEquals(1, validador.validate(new EnviarMensajeRequest("")).size());
        assertEquals(1, validador.validate(new EnviarMensajeRequest("   ")).size());
    }

    @Test
    void elMensajeAdmiteHasta2000Caracteres() {
        assertTrue(validador.validate(new EnviarMensajeRequest("a".repeat(2000))).isEmpty());
        assertEquals(1, validador.validate(new EnviarMensajeRequest("a".repeat(2001))).size());
    }

    @Test
    void abrirUnaConversacionExigeElCliente() {
        assertEquals(1, validador.validate(new AbrirConversacionRequest(null)).size());
        assertTrue(validador.validate(new AbrirConversacionRequest(5L)).isEmpty());
    }
}
