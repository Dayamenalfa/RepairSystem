package com.repairsystem.api.presentation.dto;

import com.repairsystem.api.domain.Verificacion;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class AdminDtos {

    private AdminDtos() {
    }

    public record TecnicoAdminResponse(
            Long id,
            String nombres,
            String apellidos,
            String email,
            String nombreTaller,
            Verificacion verificacion,
            String motivoRechazo,
            String certificadoUrl,
            Instant fechaCarga) {
    }

    public record VerificacionRequest(
            @NotNull(message = "La decisión es obligatoria") Verificacion decision,
            @Size(max = 300, message = "El motivo admite máximo 300 caracteres") String motivo) {
    }
}
