package com.repairsystem.api.presentation.dto;

import com.repairsystem.api.domain.MetodoPago;
import com.repairsystem.api.domain.Pago;
import com.repairsystem.api.presentation.dto.OrdenDtos.PagoResponse;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public final class PagoDtos {

    private PagoDtos() {
    }

    public record PagoRequest(
            @NotNull(message = "El monto es obligatorio")
            @DecimalMin(value = "0.01", message = "El monto debe ser mayor que 0") BigDecimal monto,
            @NotNull(message = "El método de pago es obligatorio") MetodoPago metodo,
            @Size(max = 300, message = "Las notas admiten máximo 300 caracteres") String notas) {
    }

    /** Abonos de una orden con el total a pagar, lo pagado y el saldo. */
    public record PagosResponse(
            List<PagoResponse> pagos, BigDecimal total, BigDecimal pagado, BigDecimal saldoPendiente) {

        public static PagosResponse de(List<Pago> pagos, BigDecimal total) {
            BigDecimal pagado = pagos.stream().map(Pago::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
            return new PagosResponse(
                    pagos.stream().map(PagosResponse::aRespuesta).toList(), total, pagado, total.subtract(pagado));
        }

        public static PagoResponse aRespuesta(Pago p) {
            return new PagoResponse(p.getId(), p.getMonto(), p.getMetodo().name(), p.getFecha(), p.getNotas());
        }
    }
}
