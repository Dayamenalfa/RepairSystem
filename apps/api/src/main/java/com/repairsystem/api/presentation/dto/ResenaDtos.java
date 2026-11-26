package com.repairsystem.api.presentation.dto;

import com.repairsystem.api.domain.Resena;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ResenaDtos {

    private ResenaDtos() {
    }

    public record CrearResenaRequest(
            @NotNull(message = "La calificación es obligatoria")
            @Min(value = 1, message = "La calificación mínima es 1")
            @Max(value = 5, message = "La calificación máxima es 5") Integer calificacion,
            @Size(max = 500, message = "El comentario admite máximo 500 caracteres") String comentario) {
    }

    /** Reseña tal como la ve el técnico: los campos de {@code Resena} del frontend y a qué reparación corresponde. */
    public record ResenaTecnicoResponse(
            Long id,
            Long ordenId,
            int calificacion,
            String comentario,
            Instant fecha,
            String codigoSeguimiento,
            String dispositivo,
            String clienteNombre) {

        public static ResenaTecnicoResponse de(Resena r) {
            var d = r.getOrden().getDispositivo();
            var u = r.getCliente().getUsuario();
            return new ResenaTecnicoResponse(
                    r.getId(), r.getOrden().getId(), r.getCalificacion(), r.getComentario(), r.getFecha(),
                    r.getOrden().getCodigoSeguimiento(), d.getMarca() + " " + d.getModelo(),
                    u.getNombres() + " " + u.getApellidos());
        }
    }

    /** {@code promedio} es null mientras no haya reseñas. {@code resenas} trae las 100 más recientes. */
    public record ResenasResponse(BigDecimal promedio, long total, List<ResenaTecnicoResponse> resenas) {
    }
}
