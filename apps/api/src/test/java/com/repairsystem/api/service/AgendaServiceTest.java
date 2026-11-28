package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.repairsystem.api.domain.Cliente;
import com.repairsystem.api.domain.ConfiguracionTaller;
import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.Prioridad;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.Verificacion;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.ConfiguracionTallerRepository;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class AgendaServiceTest {

    private final OrdenReparacionRepository ordenes = mock(OrdenReparacionRepository.class);
    private final ConfiguracionTallerRepository configuraciones = mock(ConfiguracionTallerRepository.class);
    private final TecnicoRepository tecnicos = mock(TecnicoRepository.class);
    private final ConfiguracionService configuracion = new ConfiguracionService(configuraciones, tecnicos);
    private final AgendaService agenda = new AgendaService(ordenes, configuracion);

    private final Cliente cliente = TestDatos.cliente(5L, 10L);
    private final ConfiguracionTaller config = new ConfiguracionTaller();

    AgendaServiceTest() {
        Tecnico t = new Tecnico();
        t.setId(1L);
        t.setVerificacion(Verificacion.APROBADO);
        when(tecnicos.findFirstByVerificacionOrderByIdAsc(Verificacion.APROBADO)).thenReturn(Optional.of(t));
        config.setTecnico(t);
        config.setTarifaHora(new BigDecimal("30000"));
        config.setMargenPorcentaje(new BigDecimal("20"));
        config.setHorasPorDia(new BigDecimal("6"));
        config.setDiasLaborales("LUN,MAR,MIE,JUE,VIE");
        config.setHoraInicio(LocalTime.of(8, 0));
        config.setHoraFin(LocalTime.of(17, 0));
        config.setGarantiaDiasPorDefecto(30);
        when(configuraciones.findByTecnicoId(1L)).thenReturn(Optional.of(config));
    }

    /** Hora del taller en noviembre de 2026. El 23 es lunes. */
    private static Instant en(int dia, int hora, int minuto) {
        return ZonedDateTime.of(2026, 11, dia, hora, minuto, 0, 0, PlanificadorEntrega.ZONA).toInstant();
    }

    private OrdenReparacion orden(long id, Prioridad prioridad, String horas, int ingresoDia) {
        OrdenReparacion o = TestDatos.orden(id, cliente, EstadoOrden.RECIBIDO, prioridad, horas);
        o.setFechaIngreso(en(ingresoDia, 10, 0));
        return o;
    }

    @Test
    void laOrdenUrgenteSeAtiendePrimeroAunqueHayaLlegadoDespues() {
        OrdenReparacion normalVieja = orden(1, Prioridad.NORMAL, "2", 20);
        OrdenReparacion urgente = orden(2, Prioridad.URGENTE, "3", 22);
        OrdenReparacion normalNueva = orden(3, Prioridad.NORMAL, "1", 21);
        when(ordenes.findByEstadoIn(any())).thenReturn(List.of(normalVieja, urgente, normalNueva));

        agenda.replanificar(config, en(23, 7, 0));

        assertEquals(en(23, 8, 0), urgente.getFechaInicioProgramada());
        assertEquals(en(23, 11, 0), urgente.getFechaEntregaEstimada());
        assertEquals(en(23, 11, 0), normalVieja.getFechaInicioProgramada());
        assertEquals(en(23, 13, 0), normalVieja.getFechaEntregaEstimada());
        assertEquals(en(23, 13, 0), normalNueva.getFechaInicioProgramada());
        assertEquals(en(23, 14, 0), normalNueva.getFechaEntregaEstimada());
    }

    @Test
    void aIgualPrioridadVaPrimeroLaQueIngresoAntes() {
        OrdenReparacion tarde = orden(1, Prioridad.NORMAL, "1", 22);
        OrdenReparacion temprano = orden(2, Prioridad.NORMAL, "1", 20);
        when(ordenes.findByEstadoIn(any())).thenReturn(List.of(tarde, temprano));

        agenda.replanificar(config, en(23, 7, 0));

        assertEquals(en(23, 8, 0), temprano.getFechaInicioProgramada());
        assertEquals(en(23, 9, 0), tarde.getFechaInicioProgramada());
    }

    @Test
    void unTrabajoLargoSeParteEnVariosDiasYElSiguienteEmpiezaDondeTermina() {
        OrdenReparacion larga = orden(1, Prioridad.ALTA, "8", 20);
        OrdenReparacion corta = orden(2, Prioridad.NORMAL, "2", 20);
        when(ordenes.findByEstadoIn(any())).thenReturn(List.of(corta, larga));

        agenda.replanificar(config, en(23, 7, 0));

        // 6 h el lunes y 2 h el martes (8:00 a 10:00); luego 2 h más el martes.
        assertEquals(en(23, 8, 0), larga.getFechaInicioProgramada());
        assertEquals(en(24, 10, 0), larga.getFechaEntregaEstimada());
        assertEquals(en(24, 10, 0), corta.getFechaInicioProgramada());
        assertEquals(en(24, 12, 0), corta.getFechaEntregaEstimada());
    }

    @Test
    void unaOrdenSinHorasNoOcupaAgendaYPierdeSuFechaAnterior() {
        OrdenReparacion sinHoras = orden(1, Prioridad.URGENTE, "0", 20);
        sinHoras.setFechaInicioProgramada(en(23, 8, 0));
        sinHoras.setFechaEntregaEstimada(en(23, 10, 0));
        OrdenReparacion conHoras = orden(2, Prioridad.NORMAL, "2", 21);
        when(ordenes.findByEstadoIn(any())).thenReturn(List.of(sinHoras, conHoras));

        agenda.replanificar(config, en(23, 7, 0));

        assertNull(sinHoras.getFechaInicioProgramada());
        assertNull(sinHoras.getFechaEntregaEstimada());
        assertEquals(en(23, 8, 0), conHoras.getFechaInicioProgramada());
    }

    @Test
    void sinOrdenesActivasNoHayNadaQueReplanificar() {
        when(ordenes.findByEstadoIn(any())).thenReturn(List.of());
        agenda.replanificar(config, en(23, 7, 0));
    }

    @Test
    void elCalendarioSoloTraeLosTrabajosQueSeCruzanConElRangoYEnOrden() {
        OrdenReparacion lunes = orden(1, Prioridad.NORMAL, "3", 20);
        lunes.setFechaInicioProgramada(en(23, 8, 0));
        lunes.setFechaEntregaEstimada(en(23, 11, 0));
        OrdenReparacion martes = orden(2, Prioridad.ALTA, "3", 20);
        martes.setFechaInicioProgramada(en(24, 9, 0));
        martes.setFechaEntregaEstimada(en(24, 12, 0));
        OrdenReparacion lejana = orden(3, Prioridad.BAJA, "3", 20);
        lejana.setFechaInicioProgramada(en(30, 9, 0));
        lejana.setFechaEntregaEstimada(en(30, 12, 0));
        OrdenReparacion sinFecha = orden(4, Prioridad.URGENTE, "0", 20);
        when(ordenes.findByEstadoIn(any())).thenReturn(List.of(martes, lejana, sinFecha, lunes));

        var soloLunes = agenda.calendario(LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 23));
        assertEquals(1, soloLunes.size());
        assertEquals(1L, soloLunes.get(0).ordenId());
        assertEquals("Samsung Galaxy A54", soloLunes.get(0).titulo());
        assertEquals("Carlos Demo", soloLunes.get(0).clienteNombre());

        var semana = agenda.calendario(LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 27));
        assertEquals(List.of(1L, 2L), semana.stream().map(e -> e.ordenId()).toList());
    }

    @Test
    void unTrabajoQueTerminaDespuesDelRangoPeroEmpezoAntesTambienSeMuestra() {
        OrdenReparacion larga = orden(1, Prioridad.NORMAL, "8", 20);
        larga.setFechaInicioProgramada(en(23, 8, 0));
        larga.setFechaEntregaEstimada(en(24, 10, 0));
        when(ordenes.findByEstadoIn(any())).thenReturn(List.of(larga));

        assertEquals(1, agenda.calendario(LocalDate.of(2026, 11, 24), LocalDate.of(2026, 11, 24)).size());
        assertTrue(agenda.calendario(LocalDate.of(2026, 11, 25), LocalDate.of(2026, 11, 25)).isEmpty());
    }

    @Test
    void elCalendarioRechazaUnRangoAlReves() {
        ApiException e = assertThrows(ApiException.class,
                () -> agenda.calendario(LocalDate.of(2026, 11, 24), LocalDate.of(2026, 11, 23)));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    @Test
    void laDisponibilidadSumaLaColaDelTaller() {
        Instant sinCola = agenda.disponibilidad(new BigDecimal("2")).fechaEntregaEstimada();
        when(ordenes.sumarHorasEstimadas(any())).thenReturn(new BigDecimal("30"));
        Instant conCola = agenda.disponibilidad(new BigDecimal("2")).fechaEntregaEstimada();

        assertTrue(sinCola.isAfter(Instant.now()));
        assertTrue(conCola.isAfter(sinCola));
    }

    @Test
    void laDisponibilidadExigeHorasValidas() {
        for (String horas : new String[] {"0", "-1", "501"}) {
            ApiException e = assertThrows(ApiException.class, () -> agenda.disponibilidad(new BigDecimal(horas)));
            assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        }
        assertThrows(ApiException.class, () -> agenda.disponibilidad(null));
    }
}
