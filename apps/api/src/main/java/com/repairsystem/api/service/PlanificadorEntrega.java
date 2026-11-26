package com.repairsystem.api.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Set;

/**
 * Calcula cuándo quedaría lista una reparación (D-06): el taller trabaja {@code horasPorDia} horas en
 * cada día laboral, empezando a {@code horaInicio} y sin pasar de {@code horaFin}. Las horas que ya
 * tiene en cola van antes de las de este trabajo. Es una función pura para probarla sin base de datos.
 */
public final class PlanificadorEntrega {

    /** Zona horaria del taller (Valledupar). */
    public static final ZoneId ZONA = ZoneId.of("America/Bogota");

    private static final int MAX_DIAS_A_RECORRER = 800;

    private PlanificadorEntrega() {
    }

    /**
     * @param desde       momento a partir del cual se puede empezar a trabajar
     * @param horas       horas de trabajo (cola pendiente + este trabajo)
     * @param horasPorDia horas productivas por día laboral
     * @param dias        días de la semana en que se trabaja (no puede estar vacío)
     * @param inicio      hora a la que empieza la jornada
     * @param fin         hora a la que termina la jornada
     * @return el instante en que terminan las horas indicadas
     */
    public static Instant calcular(
            Instant desde, BigDecimal horas, BigDecimal horasPorDia, Set<DayOfWeek> dias,
            LocalTime inicio, LocalTime fin, ZoneId zona) {
        return calcularMinutos(desde, minutos(horas), horasPorDia, dias, inicio, fin, zona);
    }

    /** Igual que {@link #calcular} pero con el trabajo expresado en minutos (la agenda cuenta en minutos). */
    public static Instant calcularMinutos(
            Instant desde, long minutosDeTrabajo, BigDecimal horasPorDia, Set<DayOfWeek> dias,
            LocalTime inicio, LocalTime fin, ZoneId zona) {
        if (dias.isEmpty()) {
            throw new IllegalArgumentException("Debe haber al menos un día laboral");
        }
        long restante = minutosDeTrabajo;
        long jornada = Duration.between(inicio, fin).toMinutes();
        long capacidadDia = Math.min(minutos(horasPorDia), jornada);
        if (capacidadDia <= 0) {
            throw new IllegalArgumentException("La jornada del taller no tiene horas disponibles");
        }
        ZonedDateTime ahora = desde.atZone(zona);
        if (restante <= 0) {
            return desde;
        }
        LocalDate dia = ahora.toLocalDate();
        LocalTime horaActual = ahora.toLocalTime().truncatedTo(ChronoUnit.MINUTES);
        for (int i = 0; i < MAX_DIAS_A_RECORRER; i++, dia = dia.plusDays(1)) {
            if (!dias.contains(dia.getDayOfWeek())) {
                continue;
            }
            LocalTime comienzo = inicio;
            long disponible = capacidadDia;
            if (i == 0) {
                // Hoy solo se trabaja desde ahora hasta el cierre.
                if (horaActual.isAfter(inicio)) {
                    comienzo = horaActual;
                }
                long hastaElCierre = Duration.between(comienzo, fin).toMinutes();
                if (hastaElCierre <= 0) {
                    continue;
                }
                disponible = Math.min(capacidadDia, hastaElCierre);
            }
            if (restante <= disponible) {
                return dia.atTime(comienzo).plusMinutes(restante).atZone(zona).toInstant();
            }
            restante -= disponible;
        }
        throw new IllegalStateException("No se pudo calcular la fecha de entrega");
    }

    /** Minutos de trabajo que representan las horas indicadas (se redondea hacia arriba). */
    public static long minutosDe(BigDecimal horas) {
        return minutos(horas);
    }

    private static long minutos(BigDecimal horas) {
        return horas.multiply(new BigDecimal("60")).setScale(0, RoundingMode.CEILING).longValueExact();
    }
}
