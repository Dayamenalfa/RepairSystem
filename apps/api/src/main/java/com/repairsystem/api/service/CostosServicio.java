package com.repairsystem.api.service;

import com.repairsystem.api.domain.Material;
import com.repairsystem.api.domain.MaterialRequerido;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Costo de los materiales de un servicio del catálogo, a los precios actuales del inventario. */
public final class CostosServicio {

    private CostosServicio() {
    }

    public static BigDecimal materiales(List<MaterialRequerido> requeridos, Map<Long, Material> inventario) {
        BigDecimal total = BigDecimal.ZERO;
        for (MaterialRequerido r : requeridos) {
            Material m = inventario.get(r.getMaterialId());
            if (m != null) {
                total = total.add(r.getCantidad().multiply(m.getCostoUnitario()));
            }
        }
        return total;
    }
}
