package com.repairsystem.api.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Fórmula de precio del proyecto (D-05):
 * {@code total = (materiales + horas × tarifa) × (1 + margen / 100)}.
 * Son funciones puras para poder probarlas sin base de datos.
 */
public final class CotizadorPrecio {

    private static final BigDecimal CIEN = new BigDecimal("100");

    private CotizadorPrecio() {
    }

    /** Desglose que se muestra al cliente. Todos los importes en pesos con 2 decimales. */
    public record Desglose(BigDecimal costoMateriales, BigDecimal costoManoObra, BigDecimal margenPorcentaje,
            BigDecimal total) {
    }

    /** Calcula el desglose con la mano de obra a partir de las horas y la tarifa por hora. */
    public static Desglose calcular(
            BigDecimal costoMateriales, BigDecimal horas, BigDecimal tarifaHora, BigDecimal margenPorcentaje) {
        return conManoDeObra(costoMateriales, horas.multiply(tarifaHora), margenPorcentaje);
    }

    /** Igual que {@link #calcular}, pero con la mano de obra ya definida (cotización manual del técnico). */
    public static Desglose conManoDeObra(
            BigDecimal costoMateriales, BigDecimal costoManoObra, BigDecimal margenPorcentaje) {
        BigDecimal materiales = dinero(costoMateriales);
        BigDecimal manoObra = dinero(costoManoObra);
        BigDecimal margen = margenPorcentaje.setScale(2, RoundingMode.HALF_UP);
        BigDecimal factor = BigDecimal.ONE.add(margenPorcentaje.divide(CIEN));
        BigDecimal total = dinero(materiales.add(manoObra).multiply(factor));
        return new Desglose(materiales, manoObra, margen, total);
    }

    private static BigDecimal dinero(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }
}
