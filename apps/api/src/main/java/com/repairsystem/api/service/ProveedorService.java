package com.repairsystem.api.service;

import com.repairsystem.api.domain.Proveedor;
import com.repairsystem.api.presentation.dto.MaterialDtos.ProveedorRequest;
import com.repairsystem.api.presentation.dto.MaterialDtos.ProveedorResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.ProveedorRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProveedorService {

    private final ProveedorRepository proveedores;

    public ProveedorService(ProveedorRepository proveedores) {
        this.proveedores = proveedores;
    }

    @Transactional(readOnly = true)
    public List<ProveedorResponse> listar() {
        return proveedores.findAllByOrderByNombreAsc().stream().map(ProveedorResponse::de).toList();
    }

    @Transactional
    public ProveedorResponse crear(ProveedorRequest r) {
        String nit = r.nit() == null || r.nit().isBlank() ? null : r.nit().trim();
        if (nit != null && proveedores.existsByNit(nit)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe un proveedor con ese NIT");
        }
        Proveedor p = new Proveedor();
        p.setNombre(r.nombre().trim());
        p.setNit(nit);
        p.setTelefono(r.telefono());
        p.setCorreo(r.correo());
        p.setDireccion(r.direccion());
        return ProveedorResponse.de(proveedores.save(p));
    }
}
