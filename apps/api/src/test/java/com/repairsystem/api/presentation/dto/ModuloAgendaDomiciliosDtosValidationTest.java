package com.repairsystem.api.presentation.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.repairsystem.api.domain.EstadoDomicilio;
import com.repairsystem.api.domain.TipoDomicilio;
import com.repairsystem.api.presentation.dto.DomicilioDtos.CambiarEstadoDomicilioRequest;
import com.repairsystem.api.presentation.dto.DomicilioDtos.CrearDomicilioRequest;
import com.repairsystem.api.presentation.dto.OrdenDtos.AccionAprobacion;
import com.repairsystem.api.presentation.dto.OrdenDtos.AjustarCostosRequest;
import com.repairsystem.api.presentation.dto.OrdenDtos.RespuestaOrdenRequest;
import com.repairsystem.api.presentation.dto.ResenaDtos.CrearResenaRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Validaciones de entrada de domicilios, reseñas, aprobación y costos de órdenes. */
class ModuloAgendaDomiciliosDtosValidationTest {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    private Set<String> campos(Object objeto) {
        return validador.validate(objeto).stream().map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
    }

    @Test
    void aceptaUnDomicilioValido() {
        var r = new CrearDomicilioRequest(TipoDomicilio.RECOGIDA, null, "Calle 15 # 10-20", "Centro", null, null, null);
        assertTrue(campos(r).isEmpty());
    }

    @Test
    void elDomicilioNecesitaTipoYDireccion() {
        var r = new CrearDomicilioRequest(null, null, "  ", null, null, null, null);
        assertEquals(Set.of("tipo", "direccion"), campos(r));
    }

    @Test
    void elDomicilioLimitaElLargoDeSusTextos() {
        var r = new CrearDomicilioRequest(TipoDomicilio.ENTREGA, 1L, "x".repeat(201), "y".repeat(81),
                "z".repeat(301), "w".repeat(51), null);
        assertEquals(Set.of("direccion", "barrio", "referencias", "ventanaHoraria"), campos(r));
    }

    @Test
    void elCambioDeEstadoDeDomicilioNecesitaElEstado() {
        assertEquals(Set.of("estado"), campos(new CambiarEstadoDomicilioRequest(null, null)));
        assertTrue(campos(new CambiarEstadoDomicilioRequest(EstadoDomicilio.CANCELADA, "Ya no lo necesito")).isEmpty());
    }

    @Test
    void laCalificacionVaDeUnoACinco() {
        assertTrue(campos(new CrearResenaRequest(1, null)).isEmpty());
        assertTrue(campos(new CrearResenaRequest(5, "Muy bien")).isEmpty());
        assertEquals(Set.of("calificacion"), campos(new CrearResenaRequest(0, null)));
        assertEquals(Set.of("calificacion"), campos(new CrearResenaRequest(6, null)));
        assertEquals(Set.of("calificacion"), campos(new CrearResenaRequest(null, null)));
    }

    @Test
    void elComentarioDeLaResenaAdmiteHasta500Caracteres() {
        assertEquals(Set.of("comentario"), campos(new CrearResenaRequest(4, "x".repeat(501))));
    }

    @Test
    void laRespuestaDelClienteNecesitaLaAccion() {
        assertEquals(Set.of("accion"), campos(new RespuestaOrdenRequest(null, null)));
        assertTrue(campos(new RespuestaOrdenRequest(AccionAprobacion.RECHAZAR, "Muy caro")).isEmpty());
        assertEquals(Set.of("motivo"), campos(new RespuestaOrdenRequest(AccionAprobacion.RECHAZAR, "x".repeat(301))));
    }

    @Test
    void losCostosNoPuedenSerNegativosNiExagerados() {
        assertTrue(campos(new AjustarCostosRequest(new BigDecimal("2.5"), new BigDecimal("80000"))).isEmpty());
        assertEquals(Set.of("horasEstimadas", "costoManoObra"),
                campos(new AjustarCostosRequest(new BigDecimal("-1"), new BigDecimal("-5"))));
        assertEquals(Set.of("horasEstimadas"), campos(new AjustarCostosRequest(new BigDecimal("501"), null)));
    }
}
