package com.repairsystem.api.service;

import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.Material;
import com.repairsystem.api.domain.MaterialOrden;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.TipoNotificacion;
import com.repairsystem.api.presentation.dto.MaterialDtos.UsarMaterialRequest;
import com.repairsystem.api.presentation.dto.OrdenDtos.MaterialUsadoResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.MaterialOrdenRepository;
import com.repairsystem.api.repository.MaterialRepository;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Materiales que el técnico usa en cada reparación: descuentan del inventario y suman al costo. */
@Service
public class OrdenMaterialService {

    private final OrdenReparacionRepository ordenes;
    private final MaterialRepository materiales;
    private final MaterialOrdenRepository materialesOrden;
    private final Notificador notificador;

    public OrdenMaterialService(
            OrdenReparacionRepository ordenes, MaterialRepository materiales, MaterialOrdenRepository materialesOrden,
            Notificador notificador) {
        this.ordenes = ordenes;
        this.materiales = materiales;
        this.materialesOrden = materialesOrden;
        this.notificador = notificador;
    }

    @Transactional(readOnly = true)
    public List<MaterialUsadoResponse> listar(Long ordenId) {
        orden(ordenId);
        return materialesOrden.findByOrdenIdOrderByFechaAscIdAsc(ordenId).stream().map(OrdenMaterialService::aRespuesta).toList();
    }

    @Transactional
    public MaterialUsadoResponse agregar(Long ordenId, UsarMaterialRequest r) {
        OrdenReparacion orden = orden(ordenId);
        if (orden.getEstado() == EstadoOrden.ENTREGADO || orden.getEstado() == EstadoOrden.CANCELADO) {
            throw new ApiException(HttpStatus.CONFLICT, "No se pueden agregar materiales a una orden " + orden.getEstado());
        }
        Material material = materiales.findById(r.materialId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Material no encontrado"));
        if (!material.isActivo()) {
            throw new ApiException(HttpStatus.CONFLICT, "El material " + material.getNombre() + " está inactivo");
        }
        if (material.getStock().compareTo(r.cantidad()) < 0) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Stock insuficiente de " + material.getNombre() + " (disponible: " + material.getStock().stripTrailingZeros().toPlainString() + ")");
        }
        boolean estabaBien = material.getStock().compareTo(material.getStockMinimo()) > 0;
        material.setStock(material.getStock().subtract(r.cantidad()));
        if (estabaBien && material.getStock().compareTo(material.getStockMinimo()) <= 0) {
            notificador.aTecnicos(TipoNotificacion.STOCK_BAJO, "Material por agotarse",
                    material.getNombre() + " quedó en " + material.getStock().stripTrailingZeros().toPlainString()
                            + " (mínimo " + material.getStockMinimo().stripTrailingZeros().toPlainString() + ").",
                    "/taller/materiales");
        }

        MaterialOrden uso = new MaterialOrden();
        uso.setOrden(orden);
        uso.setMaterial(material);
        uso.setCantidad(r.cantidad());
        uso.setCostoUnitario(material.getCostoUnitario());
        uso.setFecha(Instant.now());
        return aRespuesta(materialesOrden.save(uso));
    }

    private OrdenReparacion orden(Long id) {
        return ordenes.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Orden no encontrada"));
    }

    static MaterialUsadoResponse aRespuesta(MaterialOrden m) {
        return new MaterialUsadoResponse(
                m.getMaterial().getId(), m.getMaterial().getNombre(), m.getCantidad(), m.getCostoUnitario());
    }
}
