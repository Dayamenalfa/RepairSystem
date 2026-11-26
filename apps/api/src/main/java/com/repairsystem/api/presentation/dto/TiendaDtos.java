package com.repairsystem.api.presentation.dto;

import com.repairsystem.api.domain.CategoriaTienda;
import com.repairsystem.api.domain.EnlaceTienda;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class TiendaDtos {

    private TiendaDtos() {
    }

    public record EnlaceTiendaRequest(
            @NotBlank(message = "La marca es obligatoria")
            @Size(max = 50, message = "La marca admite máximo 50 caracteres") String marca,
            @Size(max = 80, message = "El modelo admite máximo 80 caracteres") String modelo,
            @NotNull(message = "La categoría es obligatoria") CategoriaTienda categoria,
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 150, message = "El nombre admite máximo 150 caracteres") String nombre,
            @NotBlank(message = "El enlace es obligatorio")
            @Size(max = 500, message = "El enlace admite máximo 500 caracteres")
            @Pattern(regexp = "^https?://\\S+$", message = "El enlace debe empezar por http:// o https://") String url,
            @NotBlank(message = "La tienda es obligatoria")
            @Size(max = 80, message = "La tienda admite máximo 80 caracteres") String tienda) {
    }

    /** Mismos nombres que {@code EnlaceTienda} del frontend. */
    public record EnlaceTiendaResponse(
            Long id, String marca, String modelo, CategoriaTienda categoria, String nombre, String url, String tienda) {

        public static EnlaceTiendaResponse de(EnlaceTienda e) {
            return new EnlaceTiendaResponse(
                    e.getId(), e.getMarca(), e.getModelo(), e.getCategoria(), e.getNombre(), e.getUrl(), e.getTienda());
        }
    }

    public record MarcaTiendaResponse(String marca, long cantidad) {
    }
}
