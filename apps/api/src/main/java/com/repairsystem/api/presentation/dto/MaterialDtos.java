package com.repairsystem.api.presentation.dto;

import com.repairsystem.api.domain.CompraMaterial;
import com.repairsystem.api.domain.Material;
import com.repairsystem.api.domain.Proveedor;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

public final class MaterialDtos {

    private MaterialDtos() {
    }

    public record MaterialRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 100, message = "El nombre admite máximo 100 caracteres") String nombre,
            @NotBlank(message = "La categoría es obligatoria")
            @Size(max = 60, message = "La categoría admite máximo 60 caracteres") String categoria,
            @Size(max = 20, message = "La unidad admite máximo 20 caracteres") String unidad,
            @NotNull(message = "El costo unitario es obligatorio")
            @DecimalMin(value = "0.0", message = "El costo no puede ser negativo") BigDecimal costoUnitario,
            @DecimalMin(value = "0.0", message = "El stock no puede ser negativo") BigDecimal stock,
            @NotNull(message = "El stock mínimo es obligatorio")
            @DecimalMin(value = "0.0", message = "El stock mínimo no puede ser negativo") BigDecimal stockMinimo,
            Long proveedorId,
            Boolean activo) {
    }

    public record MaterialResponse(
            Long id,
            String nombre,
            String categoria,
            String unidad,
            BigDecimal costoUnitario,
            BigDecimal stock,
            BigDecimal stockMinimo,
            boolean activo,
            Long proveedorId) {

        public static MaterialResponse de(Material m) {
            return new MaterialResponse(
                    m.getId(), m.getNombre(), m.getCategoria(), m.getUnidad(), m.getCostoUnitario(),
                    m.getStock(), m.getStockMinimo(), m.isActivo(),
                    m.getProveedor() == null ? null : m.getProveedor().getId());
        }
    }

    public record CompraRequest(
            @NotNull(message = "La cantidad es obligatoria")
            @DecimalMin(value = "0.01", message = "La cantidad debe ser mayor que 0") BigDecimal cantidad,
            @NotNull(message = "El costo total es obligatorio")
            @DecimalMin(value = "0.0", message = "El costo no puede ser negativo") BigDecimal costoTotal,
            Long proveedorId,
            @Size(max = 300, message = "Las notas admiten máximo 300 caracteres") String notas) {
    }

    public record CompraResponse(Long id, Long materialId, BigDecimal cantidad, BigDecimal costoTotal, Instant fecha) {

        public static CompraResponse de(CompraMaterial c) {
            return new CompraResponse(
                    c.getId(), c.getMaterial().getId(), c.getCantidad(), c.getCostoTotal(), c.getFecha());
        }
    }

    public record ProveedorRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 100, message = "El nombre admite máximo 100 caracteres") String nombre,
            @Size(max = 20, message = "El NIT admite máximo 20 caracteres") String nit,
            @Size(max = 20, message = "El teléfono admite máximo 20 caracteres") String telefono,
            @Size(max = 150, message = "El correo admite máximo 150 caracteres") String correo,
            @Size(max = 200, message = "La dirección admite máximo 200 caracteres") String direccion) {
    }

    public record ProveedorResponse(
            Long id, String nombre, String nit, String telefono, String correo, String direccion) {

        public static ProveedorResponse de(Proveedor p) {
            return new ProveedorResponse(p.getId(), p.getNombre(), p.getNit(), p.getTelefono(), p.getCorreo(), p.getDireccion());
        }
    }

    public record UsarMaterialRequest(
            @NotNull(message = "El material es obligatorio") Long materialId,
            @NotNull(message = "La cantidad es obligatoria")
            @DecimalMin(value = "0.01", message = "La cantidad debe ser mayor que 0") BigDecimal cantidad) {
    }
}
