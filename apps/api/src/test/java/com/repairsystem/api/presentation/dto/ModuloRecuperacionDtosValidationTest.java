package com.repairsystem.api.presentation.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.repairsystem.api.presentation.dto.AuthDtos.RecuperarPasswordRequest;
import com.repairsystem.api.presentation.dto.AuthDtos.RestablecerPasswordRequest;
import com.repairsystem.api.presentation.dto.AuthDtos.VerificarCodigoRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

class ModuloRecuperacionDtosValidationTest {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void pedirElCodigoExigeUnCorreoValido() {
        assertTrue(validador.validate(new RecuperarPasswordRequest("ana@correo.com")).isEmpty());
        assertEquals(1, validador.validate(new RecuperarPasswordRequest("")).size());
        assertEquals(1, validador.validate(new RecuperarPasswordRequest("no-es-correo")).size());
        assertEquals(1, validador.validate(new RecuperarPasswordRequest(null)).size());
    }

    @Test
    void elCodigoTieneExactamenteSeisDigitos() {
        assertTrue(validador.validate(new VerificarCodigoRequest("ana@correo.com", "123456")).isEmpty());
        assertTrue(validador.validate(new VerificarCodigoRequest("ana@correo.com", " 123456 ")).isEmpty());
        assertEquals(1, validador.validate(new VerificarCodigoRequest("ana@correo.com", "12345")).size());
        assertEquals(1, validador.validate(new VerificarCodigoRequest("ana@correo.com", "1234567")).size());
        assertEquals(1, validador.validate(new VerificarCodigoRequest("ana@correo.com", "12a456")).size());
    }

    @Test
    void verificarExigeElCorreoYElCodigo() {
        assertEquals(1, validador.validate(new VerificarCodigoRequest(null, "123456")).size());
        assertEquals(1, validador.validate(new VerificarCodigoRequest("ana@correo.com", null)).size());
    }

    @Test
    void laContrasenaNuevaSigueLasMismasReglasDelRegistro() {
        assertTrue(validador.validate(new RestablecerPasswordRequest("tok", "ClaveNueva1")).isEmpty());
        assertEquals(1, validador.validate(new RestablecerPasswordRequest("tok", "clavenueva1")).size()); // sin mayúscula
        assertEquals(1, validador.validate(new RestablecerPasswordRequest("tok", "ClaveNueva")).size()); // sin número
        assertEquals(1, validador.validate(new RestablecerPasswordRequest("tok", "Cl1")).size()); // muy corta
    }

    @Test
    void restablecerExigeElPermisoTemporal() {
        assertEquals(1, validador.validate(new RestablecerPasswordRequest("", "ClaveNueva1")).size());
        assertEquals(1, validador.validate(new RestablecerPasswordRequest(null, "ClaveNueva1")).size());
    }
}
