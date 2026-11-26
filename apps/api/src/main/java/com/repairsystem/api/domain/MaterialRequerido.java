package com.repairsystem.api.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;

/** Material (y cantidad) que consume un servicio del catálogo. Vive en la tabla `servicio_material`. */
@Embeddable
public class MaterialRequerido {

    @Column(name = "material_id", nullable = false)
    private Long materialId;

    @Column(nullable = false)
    private BigDecimal cantidad;

    protected MaterialRequerido() {
    }

    public MaterialRequerido(Long materialId, BigDecimal cantidad) {
        this.materialId = materialId;
        this.cantidad = cantidad;
    }

    public Long getMaterialId() { return materialId; }

    public BigDecimal getCantidad() { return cantidad; }

}
