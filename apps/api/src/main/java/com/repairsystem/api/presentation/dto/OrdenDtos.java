package com.repairsystem.api.presentation.dto;

import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.GrupoEstado;
import com.repairsystem.api.domain.Prioridad;
import com.repairsystem.api.presentation.dto.DispositivoDtos.DispositivoResponse;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class OrdenDtos {

    private OrdenDtos() {
    }

    public record CrearOrdenRequest(
            @NotNull(message = "El cliente es obligatorio") Long clienteId,
            @NotNull(message = "El dispositivo es obligatorio") Long dispositivoId,
            @NotBlank(message = "La falla reportada es obligatoria")
            @Size(max = 500, message = "La falla admite máximo 500 caracteres") String fallaReportada,
            Prioridad prioridad,
            @DecimalMin(value = "0.0", message = "Las horas estimadas no pueden ser negativas") BigDecimal horasEstimadas,
            @Min(value = 0, message = "La garantía no puede ser negativa")
            @Max(value = 730, message = "La garantía admite máximo 730 días") Integer garantiaDias) {
    }

    public record CambiarEstadoRequest(
            @NotNull(message = "El estado es obligatorio") EstadoOrden estado,
            @Size(max = 500, message = "El diagnóstico admite máximo 500 caracteres") String diagnostico,
            @Size(max = 500, message = "La nota admite máximo 500 caracteres") String nota) {
    }

    public record CambiarPrioridadRequest(@NotNull(message = "La prioridad es obligatoria") Prioridad prioridad) {
    }

    /** Lo que el técnico pide al cliente cuando la orden está en ESPERANDO_APROBACION y el cliente decide. */
    public enum AccionAprobacion { APROBAR, RECHAZAR }

    public record RespuestaOrdenRequest(
            @NotNull(message = "Indica si apruebas o rechazas") AccionAprobacion accion,
            @Size(max = 300, message = "El motivo admite máximo 300 caracteres") String motivo) {
    }

    /** Horas de trabajo y mano de obra de una orden. Al menos uno de los dos campos es obligatorio. */
    public record AjustarCostosRequest(
            @DecimalMin(value = "0.0", message = "Las horas estimadas no pueden ser negativas")
            @DecimalMax(value = "500.0", message = "Las horas estimadas admiten máximo 500") BigDecimal horasEstimadas,
            @DecimalMin(value = "0.0", message = "La mano de obra no puede ser negativa")
            @DecimalMax(value = "999999999.0", message = "La mano de obra es demasiado alta") BigDecimal costoManoObra) {
    }

    public record PasoLineaTiempo(EstadoOrden estado, Instant fecha, String nota) {
    }

    public record MaterialUsadoResponse(Long materialId, String nombre, BigDecimal cantidad, BigDecimal costoUnitario) {
    }

    public record PagoResponse(Long id, BigDecimal monto, String metodo, Instant fecha, String notas) {
    }

    /** {@code url} es relativa al servidor de la API (por ejemplo {@code /api/archivos/fotos/ab12.jpg}). */
    public record FotoResponse(Long id, String url, String momento, String descripcion) {
    }

    public record ResenaResponse(Long id, Long ordenId, int calificacion, String comentario, Instant fecha) {
    }

    /** Orden en listados. Mismos nombres que el tipo Orden del frontend. */
    public record OrdenResponse(
            Long id,
            String codigoSeguimiento,
            DispositivoResponse dispositivo,
            String clienteNombre,
            EstadoOrden estado,
            GrupoEstado grupo,
            Prioridad prioridad,
            String fallaReportada,
            String diagnostico,
            BigDecimal horasEstimadas,
            Instant fechaIngreso,
            Instant fechaEntregaEstimada,
            Instant fechaEntrega,
            BigDecimal costoManoObra,
            BigDecimal costoMateriales,
            BigDecimal total,
            BigDecimal saldoPendiente,
            int garantiaDias,
            int progreso) {
    }

    /** Detalle de una orden: los campos de OrdenResponse más línea de tiempo, materiales, pagos, fotos y reseña. */
    public record OrdenDetalleResponse(
            Long id,
            String codigoSeguimiento,
            DispositivoResponse dispositivo,
            String clienteNombre,
            EstadoOrden estado,
            GrupoEstado grupo,
            Prioridad prioridad,
            String fallaReportada,
            String diagnostico,
            BigDecimal horasEstimadas,
            Instant fechaIngreso,
            Instant fechaEntregaEstimada,
            Instant fechaEntrega,
            BigDecimal costoManoObra,
            BigDecimal costoMateriales,
            BigDecimal total,
            BigDecimal saldoPendiente,
            int garantiaDias,
            int progreso,
            List<PasoLineaTiempo> lineaTiempo,
            List<MaterialUsadoResponse> materiales,
            List<PagoResponse> pagos,
            List<FotoResponse> fotos,
            ResenaResponse resena) {

        public static OrdenDetalleResponse de(OrdenResponse o, List<PasoLineaTiempo> linea) {
            return de(o, linea, List.of(), List.of());
        }

        public static OrdenDetalleResponse de(
                OrdenResponse o, List<PasoLineaTiempo> linea, List<MaterialUsadoResponse> materiales,
                List<PagoResponse> pagos) {
            return de(o, linea, materiales, pagos, null);
        }

        public static OrdenDetalleResponse de(
                OrdenResponse o, List<PasoLineaTiempo> linea, List<MaterialUsadoResponse> materiales,
                List<PagoResponse> pagos, ResenaResponse resena) {
            return de(o, linea, materiales, pagos, List.of(), resena);
        }

        public static OrdenDetalleResponse de(
                OrdenResponse o, List<PasoLineaTiempo> linea, List<MaterialUsadoResponse> materiales,
                List<PagoResponse> pagos, List<FotoResponse> fotos, ResenaResponse resena) {
            return new OrdenDetalleResponse(
                    o.id(), o.codigoSeguimiento(), o.dispositivo(), o.clienteNombre(), o.estado(), o.grupo(),
                    o.prioridad(), o.fallaReportada(), o.diagnostico(), o.horasEstimadas(), o.fechaIngreso(),
                    o.fechaEntregaEstimada(), o.fechaEntrega(), o.costoManoObra(), o.costoMateriales(), o.total(),
                    o.saldoPendiente(), o.garantiaDias(), o.progreso(), linea, materiales, pagos, fotos, resena);
        }
    }

    /** Consulta pública por código de seguimiento: sin datos personales. */
    public record SeguimientoResponse(
            String codigoSeguimiento,
            String tipo,
            String marca,
            String modelo,
            EstadoOrden estado,
            GrupoEstado grupo,
            int progreso,
            Instant fechaIngreso,
            Instant fechaEntregaEstimada,
            List<PasoLineaTiempo> lineaTiempo) {
    }
}
