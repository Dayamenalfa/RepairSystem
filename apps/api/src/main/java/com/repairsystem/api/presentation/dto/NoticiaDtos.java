package com.repairsystem.api.presentation.dto;

import com.repairsystem.api.domain.Noticia;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class NoticiaDtos {

    /** Vacío o un enlace web. Evita direcciones como javascript: que podrían ejecutar código al abrirse. */
    static final String ENLACE_WEB = "^(https?://\\S+)?$";

    private NoticiaDtos() {
    }

    public record NoticiaRequest(
            @NotBlank(message = "El título es obligatorio")
            @Size(min = 3, max = 150, message = "El título debe tener entre 3 y 150 caracteres") String titulo,
            @NotBlank(message = "El texto es obligatorio")
            @Size(max = 1000, message = "El texto admite máximo 1000 caracteres") String texto,
            @Size(max = 500, message = "El enlace admite máximo 500 caracteres")
            @Pattern(regexp = ENLACE_WEB, message = "El enlace debe empezar por http:// o https://") String enlace,
            @Size(max = 500, message = "La imagen admite máximo 500 caracteres")
            @Pattern(regexp = ENLACE_WEB, message = "La imagen debe ser un enlace http:// o https://") String imagenUrl,
            Instant vigenteHasta) {
    }

    /** Los campos de {@code Noticia} del frontend, más cuándo se publicó y si hoy es visible para los clientes. */
    public record NoticiaResponse(
            Long id, String titulo, String texto, String enlace, String imagenUrl,
            Instant publicadaDesde, Instant vigenteHasta, boolean vigente) {

        public static NoticiaResponse de(Noticia n, Instant ahora) {
            return new NoticiaResponse(
                    n.getId(), n.getTitulo(), n.getTexto(), n.getEnlace(), n.getImagenUrl(),
                    n.getPublicadaDesde(), n.getVigenteHasta(), n.estaVigente(ahora));
        }
    }
}
