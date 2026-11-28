package com.repairsystem.api.presentation.dto;

import com.repairsystem.api.domain.EstadoOrden;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class EstadisticasDtos {

    private EstadisticasDtos() {
    }

    /** SEMANA: de lunes a domingo de la semana actual. MES: el mes actual completo. */
    public enum Periodo { SEMANA, MES }

    /** Cifras para las tarjetas del inicio del técnico. */
    public record ResumenResponse(
            long ordenesEnProceso,
            long ordenesNoIniciadas,
            long entregasHoy,
            long alertasStock,
            BigDecimal satisfaccionPromedio,
            long totalResenas,
            long domiciliosPendientes,
            long cotizacionesPorRevisar,
            long mensajesSinLeer) {
    }

    /**
     * Un día de la carga de trabajo: órdenes que ingresaron, órdenes entregadas y horas de trabajo de las órdenes
     * activas cuya entrega estimada cae ese día.
     */
    public record DiaCarga(LocalDate fecha, long ingresadas, long entregadas, BigDecimal horasProgramadas) {
    }

    public record CargaTrabajoResponse(
            Periodo periodo, LocalDate desde, LocalDate hasta, List<DiaCarga> dias,
            long totalIngresadas, long totalEntregadas, BigDecimal totalHorasProgramadas) {
    }

    /** Cuántas órdenes hay en cada grupo y en cada estado. */
    public record ProyectosResponse(
            long noIniciadas, long enProceso, long terminadas, long canceladas, long total,
            Map<EstadoOrden, Long> porEstado) {
    }

    public record Calificacion(int calificacion, long cantidad) {
    }

    /** {@code promedio} es null si no hay reseñas. {@code distribucion} trae siempre las calificaciones 1 a 5. */
    public record SatisfaccionResponse(BigDecimal promedio, long total, List<Calificacion> distribucion) {
    }

    public record DiaFinanzas(LocalDate fecha, BigDecimal ingresos, BigDecimal gastos) {
    }

    /** Ingresos = abonos recibidos. Gastos = compras de materiales. Balance = ingresos - gastos. */
    public record FinanzasResponse(
            Periodo periodo, LocalDate desde, LocalDate hasta, List<DiaFinanzas> dias,
            BigDecimal totalIngresos, BigDecimal totalGastos, BigDecimal balance) {
    }
}
