package com.repairsystem.api.presentation.dto;

import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.Prioridad;
import java.math.BigDecimal;
import java.time.Instant;

public final class CalendarioDtos {

    private CalendarioDtos() {
    }

    /** Un trabajo en la agenda del taller: de {@code inicio} a {@code fin} (la fecha de entrega estimada). */
    public record EventoCalendarioResponse(
            Long ordenId,
            String codigoSeguimiento,
            String titulo,
            String clienteNombre,
            Instant inicio,
            Instant fin,
            Prioridad prioridad,
            EstadoOrden estado) {
    }

    /** Cuándo quedaría lista una reparación nueva de {@code horas} horas si se pidiera ahora. */
    public record DisponibilidadResponse(BigDecimal horas, Instant fechaEntregaEstimada) {
    }
}
