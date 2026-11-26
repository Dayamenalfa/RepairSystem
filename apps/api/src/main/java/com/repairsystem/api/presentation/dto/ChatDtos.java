package com.repairsystem.api.presentation.dto;

import com.repairsystem.api.domain.Mensaje;
import com.repairsystem.api.domain.Rol;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class ChatDtos {

    private ChatDtos() {
    }

    public record EnviarMensajeRequest(
            @NotBlank(message = "Escribe un mensaje")
            @Size(max = 2000, message = "El mensaje admite máximo 2000 caracteres") String texto) {
    }

    public record AbrirConversacionRequest(@NotNull(message = "El cliente es obligatorio") Long clienteId) {
    }

    /** Mismos nombres que {@code Conversacion} del frontend. {@code noLeidos} cuenta lo que le falta leer a quien consulta. */
    public record ConversacionResponse(
            Long id, Long clienteId, String clienteNombre, String ultimoMensaje, long noLeidos, Instant fecha) {
    }

    /** Mismos nombres que {@code Mensaje} del frontend. */
    public record MensajeResponse(Long id, Long conversacionId, Rol remitenteRol, String texto, Instant fecha, boolean leido) {

        public static MensajeResponse de(Mensaje m) {
            return new MensajeResponse(
                    m.getId(), m.getConversacion().getId(), m.getRemitenteRol(), m.getTexto(), m.getFecha(), m.isLeido());
        }
    }
}
