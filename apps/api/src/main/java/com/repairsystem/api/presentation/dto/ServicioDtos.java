package com.repairsystem.api.presentation.dto;

import com.repairsystem.api.domain.TipoDispositivo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class ServicioDtos {

    private ServicioDtos() {
    }

    public record MaterialRequeridoRequest(
            @NotNull(message = "El material es obligatorio") Long materialId,
            @NotNull(message = "La cantidad es obligatoria")
            @DecimalMin(value = "0.01", message = "La cantidad debe ser mayor que 0") BigDecimal cantidad) {
    }

    public record ServicioRequest(
            @NotNull(message = "El tipo de dispositivo es obligatorio") TipoDispositivo tipoDispositivo,
            @NotBlank(message = "La marca es obligatoria")
            @Size(max = 50, message = "La marca admite máximo 50 caracteres") String marca,
            @Size(max = 80, message = "El modelo admite máximo 80 caracteres") String modelo,
            @NotBlank(message = "El problema es obligatorio")
            @Size(max = 150, message = "El problema admite máximo 150 caracteres") String problema,
            @NotNull(message = "Las horas estimadas son obligatorias")
            @DecimalMin(value = "0.1", message = "Las horas estimadas deben ser al menos 0,1")
            @DecimalMax(value = "999.9", message = "Las horas estimadas no pueden superar 999,9") BigDecimal horasEstimadas,
            @Valid List<MaterialRequeridoRequest> materiales,
            Boolean activo) {
    }

    /** Material de un servicio con su nombre y su costo actual, para mostrarlo sin otra consulta. */
    public record MaterialRequeridoResponse(Long materialId, String nombre, BigDecimal cantidad, BigDecimal costoUnitario) {
    }

    public record ServicioResponse(
            Long id,
            TipoDispositivo tipoDispositivo,
            String marca,
            String modelo,
            String problema,
            BigDecimal horasEstimadas,
            List<MaterialRequeridoResponse> materiales,
            BigDecimal costoMateriales,
            boolean activo) {
    }

    /** Un servicio tal como lo ve el cliente al armar su cotización (sin precios internos). */
    public record ServicioOpcion(Long id, TipoDispositivo tipoDispositivo, String marca, String modelo, String problema) {
    }

    /**
     * Datos para el formulario de cotización. {@code servicios} permite filtrar en cascada
     * (tipo → marca → modelo → problema); los demás campos son listas únicas y ordenadas.
     */
    public record OpcionesCatalogoResponse(
            List<TipoDispositivo> tipos,
            List<String> marcas,
            Map<String, List<String>> modelosPorMarca,
            List<String> problemas,
            List<ServicioOpcion> servicios) {
    }
}
