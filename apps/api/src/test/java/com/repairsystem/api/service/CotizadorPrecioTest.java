package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.repairsystem.api.service.CotizadorPrecio.Desglose;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CotizadorPrecioTest {

    private static void assertDinero(String esperado, BigDecimal real) {
        assertEquals(0, new BigDecimal(esperado).compareTo(real), "esperado " + esperado + " pero fue " + real);
    }

    @Test
    void aplicaLaFormulaDelProyecto() {
        // (180.000 + 2 h × 30.000) × 1,20 = 288.000
        Desglose d = CotizadorPrecio.calcular(
                new BigDecimal("180000"), new BigDecimal("2"), new BigDecimal("30000"), new BigDecimal("20"));

        assertDinero("180000", d.costoMateriales());
        assertDinero("60000", d.costoManoObra());
        assertDinero("20", d.margenPorcentaje());
        assertDinero("288000", d.total());
    }

    @Test
    void conMargenCeroElTotalEsLaSumaDeMaterialesYManoDeObra() {
        Desglose d = CotizadorPrecio.calcular(
                new BigDecimal("8000"), new BigDecimal("1.5"), new BigDecimal("30000"), BigDecimal.ZERO);

        assertDinero("45000", d.costoManoObra());
        assertDinero("53000", d.total());
    }

    @Test
    void redondeaElTotalADosDecimales() {
        // (1.000 + 1,5 × 33.333) × 1,125 = 57.374,4375 → 57.374,44
        Desglose d = CotizadorPrecio.calcular(
                new BigDecimal("1000"), new BigDecimal("1.5"), new BigDecimal("33333"), new BigDecimal("12.5"));

        assertDinero("49999.50", d.costoManoObra());
        assertDinero("57374.44", d.total());
        assertEquals(2, d.total().scale());
    }

    @Test
    void laManoDeObraManualReemplazaHorasPorTarifa() {
        Desglose d = CotizadorPrecio.conManoDeObra(
                new BigDecimal("50000"), new BigDecimal("100000"), new BigDecimal("10"));

        assertDinero("100000", d.costoManoObra());
        assertDinero("165000", d.total());
    }
}
