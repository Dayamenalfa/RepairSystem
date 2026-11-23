package com.repairsystem.api.service;

import com.repairsystem.api.domain.MaterialOrden;
import com.repairsystem.api.domain.Pago;
import java.math.BigDecimal;
import java.util.List;

/** Cálculos de dinero de una orden. Son funciones puras para poder probarlas sin base de datos. */
public final class CostosOrden {

    private CostosOrden() {
    }

    public static BigDecimal materiales(List<MaterialOrden> usados) {
        return usados.stream()
                .map(m -> m.getCantidad().multiply(m.getCostoUnitario()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public static BigDecimal pagado(List<Pago> pagos) {
        return pagos.stream().map(Pago::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
