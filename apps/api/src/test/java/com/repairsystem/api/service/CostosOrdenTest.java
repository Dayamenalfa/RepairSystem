package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.repairsystem.api.domain.MaterialOrden;
import com.repairsystem.api.domain.Pago;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CostosOrdenTest {

    private static MaterialOrden uso(String cantidad, String costo) {
        MaterialOrden m = new MaterialOrden();
        m.setCantidad(new BigDecimal(cantidad));
        m.setCostoUnitario(new BigDecimal(costo));
        return m;
    }

    private static Pago pago(String monto) {
        Pago p = new Pago();
        p.setMonto(new BigDecimal(monto));
        return p;
    }

    @Test
    void sumaCantidadPorCostoDeLosMaterialesUsados() {
        var total = CostosOrden.materiales(List.of(uso("2", "10000"), uso("1.5", "4000")));

        assertEquals(0, new BigDecimal("26000").compareTo(total));
    }

    @Test
    void sinMaterialesNiPagosElTotalEsCero() {
        assertEquals(0, BigDecimal.ZERO.compareTo(CostosOrden.materiales(List.of())));
        assertEquals(0, BigDecimal.ZERO.compareTo(CostosOrden.pagado(List.of())));
    }

    @Test
    void sumaLosAbonos() {
        assertEquals(0, new BigDecimal("80000").compareTo(CostosOrden.pagado(List.of(pago("30000"), pago("50000")))));
    }
}
