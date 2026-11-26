package com.repairsystem.api.presentation.dto;

import com.repairsystem.api.domain.Cotizacion;
import com.repairsystem.api.domain.EstadoCotizacion;
import com.repairsystem.api.domain.TipoDispositivo;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

public final class CotizacionDtos {

    private CotizacionDtos() {
    }

    /**
     * Si se envía {@code dispositivoId}, el tipo, la marca y el modelo se toman de ese dispositivo
     * (que debe ser del cliente). Si no, los tres son obligatorios.
     */
    public record CrearCotizacionRequest(
            Long dispositivoId,
            TipoDispositivo tipoDispositivo,
            @Size(max = 50, message = "La marca admite máximo 50 caracteres") String marca,
            @Size(max = 80, message = "El modelo admite máximo 80 caracteres") String modelo,
            @NotBlank(message = "El problema es obligatorio")
            @Size(max = 150, message = "El problema admite máximo 150 caracteres") String problema,
            @Size(max = 500, message = "La descripción admite máximo 500 caracteres") String descripcion) {
    }

    /** Ajuste manual del técnico. Lo que no se envía conserva su valor actual. */
    public record AjustarCotizacionRequest(
            @DecimalMin(value = "0.1", message = "Las horas estimadas deben ser al menos 0,1")
            @DecimalMax(value = "999.9", message = "Las horas estimadas no pueden superar 999,9") BigDecimal horasEstimadas,
            @DecimalMin(value = "0.0", message = "El costo de materiales no puede ser negativo") BigDecimal costoMateriales,
            @DecimalMin(value = "0.0", message = "La mano de obra no puede ser negativa") BigDecimal costoManoObra,
            @DecimalMin(value = "0.0", message = "El margen no puede ser negativo")
            @DecimalMax(value = "100.0", message = "El margen no puede superar 100 %") BigDecimal margenPorcentaje) {
    }

    public enum AccionCotizacion {
        APROBAR, RECHAZAR
    }

    public record RespuestaCotizacionRequest(@NotNull(message = "La acción es obligatoria") AccionCotizacion accion) {
    }

    /** Cotización con su desglose. {@code ordenId} y {@code codigoSeguimiento} existen solo si fue aprobada. */
    public record CotizacionResponse(
            Long id,
            EstadoCotizacion estado,
            TipoDispositivo tipoDispositivo,
            String marca,
            String modelo,
            String problema,
            String descripcion,
            BigDecimal costoMateriales,
            BigDecimal costoManoObra,
            BigDecimal margenPorcentaje,
            BigDecimal total,
            BigDecimal horasEstimadas,
            Instant fechaEntregaEstimada,
            Instant vigenteHasta,
            Instant fechaCreacion,
            String clienteNombre,
            Long dispositivoId,
            Long ordenId,
            String codigoSeguimiento) {

        public static CotizacionResponse de(Cotizacion c, Long ordenId, String codigoSeguimiento) {
            var usuario = c.getCliente().getUsuario();
            return new CotizacionResponse(
                    c.getId(), c.getEstado(), c.getTipoDispositivo(), c.getMarca(), c.getModelo(), c.getProblema(),
                    c.getDescripcion(), c.getCostoMateriales(), c.getCostoManoObra(), c.getMargenPorcentaje(),
                    c.getTotal(), c.getHorasEstimadas(), c.getFechaEntregaEstimada(), c.getVigenteHasta(),
                    c.getFechaCreacion(), usuario.getNombres() + " " + usuario.getApellidos(),
                    c.getDispositivo() == null ? null : c.getDispositivo().getId(), ordenId, codigoSeguimiento);
        }
    }
}
