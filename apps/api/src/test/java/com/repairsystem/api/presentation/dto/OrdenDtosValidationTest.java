package com.repairsystem.api.presentation.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.repairsystem.api.domain.TipoDispositivo;
import com.repairsystem.api.presentation.dto.DispositivoDtos.DispositivoRequest;
import com.repairsystem.api.presentation.dto.OrdenDtos.CrearOrdenRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class OrdenDtosValidationTest {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void aceptaUnaRecepcionValida() {
        var r = new CrearOrdenRequest(1L, 2L, "No enciende", null, new BigDecimal("2.5"), 30);
        assertTrue(validador.validate(r).isEmpty());
    }

    @Test
    void exigeClienteDispositivoYFalla() {
        var r = new CrearOrdenRequest(null, null, " ", null, null, null);
        long campos = validador.validate(r).stream().map(v -> v.getPropertyPath().toString()).distinct().count();
        assertEquals(3, campos);
    }

    @Test
    void rechazaHorasYGarantiaNegativas() {
        var r = new CrearOrdenRequest(1L, 2L, "Falla", null, new BigDecimal("-1"), -5);
        long campos = validador.validate(r).stream().map(v -> v.getPropertyPath().toString()).distinct().count();
        assertEquals(2, campos);
    }

    @Test
    void elDispositivoNecesitaMarcaModeloYTipo() {
        var r = new DispositivoRequest(null, "", "", null, null);
        long campos = validador.validate(r).stream().map(v -> v.getPropertyPath().toString()).distinct().count();
        assertEquals(3, campos);
        assertTrue(validador.validate(new DispositivoRequest(TipoDispositivo.CELULAR, "Samsung", "A54", null, null)).isEmpty());
    }
}
