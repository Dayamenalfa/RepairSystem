package com.repairsystem.api.presentation.dto;

import com.repairsystem.api.domain.Dispositivo;
import com.repairsystem.api.domain.TipoDispositivo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class DispositivoDtos {

    private DispositivoDtos() {
    }

    public record DispositivoRequest(
            @NotNull(message = "El tipo de dispositivo es obligatorio") TipoDispositivo tipo,
            @NotBlank(message = "La marca es obligatoria")
            @Size(max = 50, message = "La marca admite máximo 50 caracteres") String marca,
            @NotBlank(message = "El modelo es obligatorio")
            @Size(max = 80, message = "El modelo admite máximo 80 caracteres") String modelo,
            @Size(max = 80, message = "El serial admite máximo 80 caracteres") String serial,
            @Size(max = 300, message = "La descripción admite máximo 300 caracteres") String descripcion) {
    }

    public record DispositivoResponse(
            Long id,
            Long clienteId,
            TipoDispositivo tipo,
            String marca,
            String modelo,
            String serial,
            String descripcion,
            boolean activo) {

        public static DispositivoResponse de(Dispositivo d) {
            return new DispositivoResponse(
                    d.getId(), d.getCliente().getId(), d.getTipo(), d.getMarca(), d.getModelo(),
                    d.getSerial(), d.getDescripcion(), d.isActivo());
        }
    }

    public record ClienteResumen(
            Long id, String nombres, String apellidos, String documento, String telefono, String email) {
    }
}
