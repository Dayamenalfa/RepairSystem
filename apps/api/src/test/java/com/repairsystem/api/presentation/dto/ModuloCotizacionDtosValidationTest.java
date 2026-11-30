package com.repairsystem.api.presentation.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.repairsystem.api.domain.TipoDispositivo;
import com.repairsystem.api.presentation.dto.CotizacionDtos.AccionCotizacion;
import com.repairsystem.api.presentation.dto.CotizacionDtos.AjustarCotizacionRequest;
import com.repairsystem.api.presentation.dto.CotizacionDtos.CrearCotizacionRequest;
import com.repairsystem.api.presentation.dto.CotizacionDtos.RespuestaCotizacionRequest;
import com.repairsystem.api.presentation.dto.ServicioDtos.MaterialRequeridoRequest;
import com.repairsystem.api.presentation.dto.ServicioDtos.ServicioRequest;
import com.repairsystem.api.presentation.dto.TallerDtos.ConfiguracionRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Validaciones de entrada de configuración del taller, catálogo y cotizaciones. */
class ModuloCotizacionDtosValidationTest {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    private Set<String> campos(Object objeto) {
        return validador.validate(objeto).stream().map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
    }

    private static ConfiguracionRequest configuracion(
            String tarifa, String margen, String horaInicio, List<String> dias, String telefono) {
        return new ConfiguracionRequest(new BigDecimal(tarifa), new BigDecimal(margen), new BigDecimal("6"),
                horaInicio, "17:00", dias, telefono, null, null, null, 30);
    }

    @Test
    void aceptaUnaConfiguracionValida() {
        assertTrue(campos(configuracion("30000", "20", "08:00", List.of("LUN", "MAR"), "3001234567")).isEmpty());
    }

    @Test
    void rechazaTarifaNegativaMargenExcesivoHoraMalFormadaYTelefonoConLetras() {
        var r = configuracion("-1", "150", "8am", List.of("LUN"), "abc");

        assertEquals(Set.of("tarifaHora", "margenPorcentaje", "horaInicio", "telefonoWhatsapp"), campos(r));
    }

    @Test
    void exigeAlMenosUnDiaLaboral() {
        assertEquals(Set.of("diasLaborales"), campos(configuracion("30000", "20", "08:00", List.of(), null)));
    }

    @Test
    void elServicioNecesitaTipoMarcaProblemaYHoras() {
        var r = new ServicioRequest(null, " ", null, "", null, null, null);

        assertEquals(Set.of("tipoDispositivo", "marca", "problema", "horasEstimadas"), campos(r));
    }

    @Test
    void validaLosMaterialesDeUnServicio() {
        var r = new ServicioRequest(TipoDispositivo.CELULAR, "Samsung", null, "Pantalla", new BigDecimal("2"),
                List.of(new MaterialRequeridoRequest(null, BigDecimal.ZERO)), true);

        assertEquals(Set.of("materiales[0].materialId", "materiales[0].cantidad"), campos(r));
    }

    @Test
    void laSolicitudDeCotizacionSoloExigeElProblema() {
        assertEquals(Set.of("problema"), campos(new CrearCotizacionRequest(null, null, null, null, " ", null)));
        assertTrue(campos(new CrearCotizacionRequest(null, TipoDispositivo.CELULAR, "Samsung", "A54", "Pantalla", null)).isEmpty());
    }

    @Test
    void elAjusteRechazaValoresNegativosYMargenExcesivo() {
        var r = new AjustarCotizacionRequest(new BigDecimal("0"), new BigDecimal("-5"), new BigDecimal("-1"), new BigDecimal("101"));

        assertEquals(Set.of("horasEstimadas", "costoMateriales", "costoManoObra", "margenPorcentaje"), campos(r));
    }

    @Test
    void laRespuestaExigeLaAccion() {
        assertEquals(Set.of("accion"), campos(new RespuestaCotizacionRequest(null)));
        assertTrue(campos(new RespuestaCotizacionRequest(AccionCotizacion.APROBAR)).isEmpty());
    }
}
