package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PlanificadorEntregaTest {

    private static final Set<DayOfWeek> LUN_A_VIE = EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY);
    private static final BigDecimal SEIS_HORAS = new BigDecimal("6");
    private static final LocalTime INICIO = LocalTime.of(8, 0);
    private static final LocalTime FIN = LocalTime.of(17, 0);

    /** Instante de una fecha y hora del taller. El 23/11/2026 es lunes. */
    private static Instant en(int dia, int hora, int minuto) {
        return ZonedDateTime.of(2026, 11, dia, hora, minuto, 0, 0, PlanificadorEntrega.ZONA).toInstant();
    }

    private static Instant calcular(Instant desde, String horas) {
        return PlanificadorEntrega.calcular(
                desde, new BigDecimal(horas), SEIS_HORAS, LUN_A_VIE, INICIO, FIN, PlanificadorEntrega.ZONA);
    }

    @Test
    void siSeEmpiezaAntesDeLaJornadaElTrabajoArrancaALaHoraDeInicio() {
        assertEquals(en(23, 12, 0), calcular(en(23, 7, 0), "4"));
    }

    @Test
    void siSeEmpiezaEnMitadDeLaJornadaSeTrabajaDesdeAhora() {
        assertEquals(en(23, 12, 30), calcular(en(23, 10, 30), "2"));
    }

    @Test
    void lasHorasQueNoCabenEnElDiaPasanAlSiguienteDiaLaboral() {
        // 6 h el lunes (8:00 a 14:00) y 2 h el martes.
        assertEquals(en(24, 10, 0), calcular(en(23, 7, 0), "8"));
    }

    @Test
    void elFinDeSemanaNoSeTrabaja() {
        // Viernes 27 a las 16:00: queda 1 h ese día y 2 h el lunes 30.
        assertEquals(en(30, 10, 0), calcular(en(27, 16, 0), "3"));
    }

    @Test
    void siSePideEnSabadoEmpiezaElLunes() {
        assertEquals(en(30, 9, 0), calcular(en(28, 10, 0), "1"));
    }

    @Test
    void siSePideDespuesDelCierreEmpiezaElDiaSiguiente() {
        assertEquals(en(24, 9, 0), calcular(en(23, 18, 0), "1"));
    }

    @Test
    void conCeroHorasDevuelveElMismoMomento() {
        Instant ahora = en(23, 10, 0);
        assertEquals(ahora, calcular(ahora, "0"));
    }

    @Test
    void sinDiasLaboralesFalla() {
        assertThrows(IllegalArgumentException.class, () -> PlanificadorEntrega.calcular(
                en(23, 7, 0), BigDecimal.ONE, SEIS_HORAS, EnumSet.noneOf(DayOfWeek.class), INICIO, FIN,
                PlanificadorEntrega.ZONA));
    }

    @Test
    void laCapacidadDelDiaNoPasaDeLaJornada() {
        // 12 h por día en una jornada de 9 h: solo caben 9 h.
        Instant fin = PlanificadorEntrega.calcular(
                en(23, 7, 0), new BigDecimal("10"), new BigDecimal("12"), LUN_A_VIE, INICIO, FIN,
                PlanificadorEntrega.ZONA);
        assertEquals(en(24, 9, 0), fin);
    }

    @Test
    void contarEnMinutosDaLoMismoQueContarEnHoras() {
        Instant porMinutos = PlanificadorEntrega.calcularMinutos(
                en(23, 7, 0), 8 * 60L, SEIS_HORAS, LUN_A_VIE, INICIO, FIN, PlanificadorEntrega.ZONA);
        assertEquals(calcular(en(23, 7, 0), "8"), porMinutos);
    }

    @Test
    void minutosDeRedondeaHaciaArriba() {
        assertEquals(90, PlanificadorEntrega.minutosDe(new BigDecimal("1.5")));
        assertEquals(6, PlanificadorEntrega.minutosDe(new BigDecimal("0.1")));
        assertEquals(0, PlanificadorEntrega.minutosDe(BigDecimal.ZERO));
    }
}
