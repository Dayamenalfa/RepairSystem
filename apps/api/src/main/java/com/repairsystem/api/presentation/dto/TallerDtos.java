package com.repairsystem.api.presentation.dto;

import com.repairsystem.api.domain.ConfiguracionTaller;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

public final class TallerDtos {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private TallerDtos() {
    }

    public record ConfiguracionRequest(
            @NotNull(message = "La tarifa por hora es obligatoria")
            @DecimalMin(value = "0.0", message = "La tarifa no puede ser negativa")
            @DecimalMax(value = "100000000", message = "La tarifa es demasiado alta") BigDecimal tarifaHora,
            @NotNull(message = "El margen es obligatorio")
            @DecimalMin(value = "0.0", message = "El margen no puede ser negativo")
            @DecimalMax(value = "100.0", message = "El margen no puede superar 100 %") BigDecimal margenPorcentaje,
            @NotNull(message = "Las horas por día son obligatorias")
            @DecimalMin(value = "0.5", message = "Las horas por día deben ser al menos 0,5")
            @DecimalMax(value = "24.0", message = "Las horas por día no pueden superar 24") BigDecimal horasPorDia,
            @NotNull(message = "La hora de inicio es obligatoria")
            @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "La hora de inicio debe tener formato HH:mm") String horaInicio,
            @NotNull(message = "La hora de fin es obligatoria")
            @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "La hora de fin debe tener formato HH:mm") String horaFin,
            @NotEmpty(message = "Indica al menos un día laboral") List<String> diasLaborales,
            @Pattern(regexp = "^(\\+?\\d{10,15})?$", message = "El WhatsApp del taller debe tener entre 10 y 15 dígitos") String telefonoWhatsapp,
            @Size(max = 80, message = "El nombre de la mensajería admite máximo 80 caracteres") String mensajeriaNombre,
            @Pattern(regexp = "^(\\+?\\d{10,15})?$", message = "El WhatsApp de la mensajería debe tener entre 10 y 15 dígitos") String mensajeriaWhatsapp,
            @Size(max = 200, message = "La dirección del taller admite máximo 200 caracteres") String direccionTaller,
            @NotNull(message = "La garantía por defecto es obligatoria")
            @Min(value = 0, message = "La garantía no puede ser negativa")
            @Max(value = 365, message = "La garantía no puede superar 365 días") Integer garantiaDiasPorDefecto) {
    }

    /**
     * Configuración del taller. Para el cliente, {@code tarifaHora} y {@code margenPorcentaje} llegan
     * como {@code null}: son datos internos del taller.
     */
    public record ConfiguracionResponse(
            BigDecimal tarifaHora,
            BigDecimal margenPorcentaje,
            BigDecimal horasPorDia,
            String horaInicio,
            String horaFin,
            List<String> diasLaborales,
            String telefonoWhatsapp,
            String mensajeriaNombre,
            String mensajeriaWhatsapp,
            String direccionTaller,
            int garantiaDiasPorDefecto) {

        public static ConfiguracionResponse completa(ConfiguracionTaller c) {
            return de(c, c.getTarifaHora(), c.getMargenPorcentaje());
        }

        public static ConfiguracionResponse parcial(ConfiguracionTaller c) {
            return de(c, null, null);
        }

        private static ConfiguracionResponse de(ConfiguracionTaller c, BigDecimal tarifa, BigDecimal margen) {
            return new ConfiguracionResponse(
                    tarifa, margen, c.getHorasPorDia(),
                    c.getHoraInicio().format(HORA), c.getHoraFin().format(HORA),
                    c.getDiasLaborales().isBlank() ? List.of() : Arrays.asList(c.getDiasLaborales().split(",")),
                    c.getTelefonoWhatsapp(), c.getMensajeriaNombre(), c.getMensajeriaWhatsapp(),
                    c.getTecnico().getDireccionTaller(), c.getGarantiaDiasPorDefecto());
        }
    }
}
