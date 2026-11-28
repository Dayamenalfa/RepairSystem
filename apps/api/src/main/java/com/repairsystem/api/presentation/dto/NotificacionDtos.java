package com.repairsystem.api.presentation.dto;

import com.repairsystem.api.domain.CanalNotificacion;
import com.repairsystem.api.domain.Notificacion;
import com.repairsystem.api.domain.PreferenciaNotificacion;
import com.repairsystem.api.domain.TipoNotificacion;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class NotificacionDtos {

    private NotificacionDtos() {
    }

    /** Mismos nombres que {@code Notificacion} del frontend. */
    public record NotificacionResponse(
            Long id, TipoNotificacion tipo, String titulo, String mensaje, String enlaceInterno,
            boolean leida, Instant fecha) {

        public static NotificacionResponse de(Notificacion n) {
            return new NotificacionResponse(
                    n.getId(), n.getTipo(), n.getTitulo(), n.getMensaje(), n.getEnlaceInterno(),
                    n.isLeida(), n.getFecha());
        }
    }

    /** Un canal que se quiere activar o apagar. {@code activo} es obligatorio (se valida en el servicio). */
    public record PreferenciaRequest(
            CanalNotificacion canal,
            Boolean activo,
            @Size(max = 40, message = "El ID de chat admite máximo 40 caracteres") String telegramChatId) {
    }

    public record PreferenciaResponse(CanalNotificacion canal, boolean activo, String telegramChatId) {

        public static PreferenciaResponse de(PreferenciaNotificacion p) {
            return new PreferenciaResponse(p.getCanal(), p.isActivo(), p.getTelegramChatId());
        }
    }
}
