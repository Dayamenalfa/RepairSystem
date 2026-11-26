package com.repairsystem.api.presentation.dto;

import com.repairsystem.api.domain.EstadoDomicilio;
import com.repairsystem.api.domain.SolicitudDomicilio;
import com.repairsystem.api.domain.TipoDomicilio;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;

public final class DomicilioDtos {

    private DomicilioDtos() {
    }

    public record CrearDomicilioRequest(
            @NotNull(message = "Indica si es recogida o entrega") TipoDomicilio tipo,
            Long ordenId,
            @NotBlank(message = "La dirección es obligatoria")
            @Size(max = 200, message = "La dirección admite máximo 200 caracteres") String direccion,
            @Size(max = 80, message = "El barrio admite máximo 80 caracteres") String barrio,
            @Size(max = 300, message = "Las referencias admiten máximo 300 caracteres") String referencias,
            @Size(max = 50, message = "La ventana horaria admite máximo 50 caracteres") String ventanaHoraria,
            LocalDate fechaPreferida) {
    }

    /** Cliente: solo {@code CANCELADA}, con motivo. Técnico: {@code CONFIRMADA}, {@code RECOGIDA} o {@code ENTREGADA}. */
    public record CambiarEstadoDomicilioRequest(
            @NotNull(message = "El estado es obligatorio") EstadoDomicilio estado,
            @Size(max = 300, message = "El motivo admite máximo 300 caracteres") String motivo) {
    }

    /** Mismos nombres que {@code SolicitudDomicilio} del frontend, más datos del cliente y de la orden. */
    public record DomicilioResponse(
            Long id,
            Long ordenId,
            String codigoSeguimiento,
            TipoDomicilio tipo,
            EstadoDomicilio estado,
            String direccion,
            String barrio,
            String referencias,
            String ventanaHoraria,
            LocalDate fechaPreferida,
            String whatsappUrl,
            String motivoCancelacion,
            String clienteNombre,
            String clienteTelefono,
            Instant fechaCreacion) {

        public static DomicilioResponse de(SolicitudDomicilio s) {
            var usuario = s.getCliente().getUsuario();
            return new DomicilioResponse(
                    s.getId(),
                    s.getOrden() == null ? null : s.getOrden().getId(),
                    s.getOrden() == null ? null : s.getOrden().getCodigoSeguimiento(),
                    s.getTipo(), s.getEstado(), s.getDireccion(), s.getBarrio(), s.getReferencias(),
                    s.getVentanaHoraria(), s.getFechaPreferida(), s.getWhatsappUrl(), s.getMotivoCancelacion(),
                    usuario.getNombres() + " " + usuario.getApellidos(), s.getCliente().getTelefono(),
                    s.getFechaCreacion());
        }
    }
}
