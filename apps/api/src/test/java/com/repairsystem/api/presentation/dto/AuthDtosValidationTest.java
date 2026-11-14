package com.repairsystem.api.presentation.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.repairsystem.api.presentation.dto.AuthDtos.RegistroClienteRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

class AuthDtosValidationTest {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    /** Cuenta campos distintos con error (un mismo campo podría reportarse más de una vez). */
    private long camposInvalidos(RegistroClienteRequest peticion) {
        return validador.validate(peticion).stream()
                .map(v -> v.getPropertyPath().toString())
                .distinct()
                .count();
    }

    private RegistroClienteRequest peticion(String password, boolean acepta) {
        return new RegistroClienteRequest(
                "Ana", "Pérez", "1065000111", "ana@correo.com", "3001112233", null, null, password, acepta);
    }

    @Test
    void aceptaUnRegistroValido() {
        assertTrue(validador.validate(peticion("Clave1234", true)).isEmpty());
    }

    @Test
    void rechazaContrasenasDebiles() {
        assertEquals(1, camposInvalidos(peticion("clave1234", true))); // sin mayúscula
        assertEquals(1, camposInvalidos(peticion("ClaveSinNumero", true)));
        assertEquals(1, camposInvalidos(peticion("Cl1", true))); // muy corta
    }

    @Test
    void exigeAceptarElTratamientoDeDatos() {
        assertEquals(1, camposInvalidos(peticion("Clave1234", false)));
    }
}
