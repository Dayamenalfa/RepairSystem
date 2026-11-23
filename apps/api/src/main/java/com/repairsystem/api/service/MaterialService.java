package com.repairsystem.api.service;

import com.repairsystem.api.domain.CompraMaterial;
import com.repairsystem.api.domain.Material;
import com.repairsystem.api.domain.Proveedor;
import com.repairsystem.api.presentation.dto.MaterialDtos.CompraRequest;
import com.repairsystem.api.presentation.dto.MaterialDtos.CompraResponse;
import com.repairsystem.api.presentation.dto.MaterialDtos.MaterialRequest;
import com.repairsystem.api.presentation.dto.MaterialDtos.MaterialResponse;
import com.repairsystem.api.presentation.dto.PageResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.CompraMaterialRepository;
import com.repairsystem.api.repository.MaterialRepository;
import com.repairsystem.api.repository.ProveedorRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Inventario de materiales del taller y sus compras (RF-016). */
@Service
public class MaterialService {

    private final MaterialRepository materiales;
    private final CompraMaterialRepository compras;
    private final ProveedorRepository proveedores;
    private final TecnicoRepository tecnicos;

    public MaterialService(
            MaterialRepository materiales,
            CompraMaterialRepository compras,
            ProveedorRepository proveedores,
            TecnicoRepository tecnicos) {
        this.materiales = materiales;
        this.compras = compras;
        this.proveedores = proveedores;
        this.tecnicos = tecnicos;
    }

    @Transactional(readOnly = true)
    public PageResponse<MaterialResponse> listar(String q, int page, int size) {
        String patron = "%" + (q == null ? "" : q.trim().toLowerCase(Locale.ROOT)) + "%";
        var paginacion = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        return PageResponse.de(materiales.buscar(patron, paginacion), MaterialResponse::de);
    }

    @Transactional(readOnly = true)
    public List<MaterialResponse> alertas() {
        return materiales.alertas().stream().map(MaterialResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public MaterialResponse obtener(Long id) {
        return MaterialResponse.de(buscar(id));
    }

    @Transactional
    public MaterialResponse crear(AuthenticatedUser usuario, MaterialRequest r) {
        var tecnico = tecnicos.findByUsuarioId(usuario.id())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Tu usuario no tiene perfil de técnico"));
        Material m = new Material();
        m.setTecnico(tecnico);
        m.setStock(r.stock() == null ? BigDecimal.ZERO : r.stock());
        m.setActivo(r.activo() == null || r.activo());
        aplicar(m, r);
        return MaterialResponse.de(materiales.save(m));
    }

    /** El stock no se edita aquí: cambia con las compras y con el uso en las órdenes. */
    @Transactional
    public MaterialResponse actualizar(Long id, MaterialRequest r) {
        Material m = buscar(id);
        if (r.activo() != null) {
            m.setActivo(r.activo());
        }
        aplicar(m, r);
        return MaterialResponse.de(m);
    }

    @Transactional
    public CompraResponse registrarCompra(Long id, CompraRequest r) {
        Material m = buscar(id);
        Proveedor proveedor = r.proveedorId() == null ? m.getProveedor() : proveedor(r.proveedorId());

        CompraMaterial compra = new CompraMaterial();
        compra.setMaterial(m);
        compra.setProveedor(proveedor);
        compra.setCantidad(r.cantidad());
        compra.setCostoTotal(r.costoTotal());
        compra.setFecha(Instant.now());
        compra.setNotas(r.notas() == null || r.notas().isBlank() ? null : r.notas().trim());

        m.setStock(m.getStock().add(r.cantidad()));
        if (r.costoTotal().signum() > 0) {
            m.setCostoUnitario(r.costoTotal().divide(r.cantidad(), 2, RoundingMode.HALF_UP));
        }
        if (proveedor != null) {
            m.setProveedor(proveedor);
        }
        return CompraResponse.de(compras.save(compra));
    }

    private void aplicar(Material m, MaterialRequest r) {
        m.setNombre(r.nombre().trim());
        m.setCategoria(r.categoria().trim());
        m.setUnidad(r.unidad() == null || r.unidad().isBlank() ? "unidad" : r.unidad().trim());
        m.setCostoUnitario(r.costoUnitario());
        m.setStockMinimo(r.stockMinimo());
        if (r.proveedorId() != null) {
            m.setProveedor(proveedor(r.proveedorId()));
        }
    }

    private Proveedor proveedor(Long id) {
        return proveedores.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Proveedor no encontrado"));
    }

    private Material buscar(Long id) {
        return materiales.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Material no encontrado"));
    }
}
