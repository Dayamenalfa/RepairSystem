package com.repairsystem.api.repository;

import com.repairsystem.api.domain.Proveedor;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProveedorRepository extends JpaRepository<Proveedor, Long> {

    boolean existsByNit(String nit);

    List<Proveedor> findAllByOrderByNombreAsc();

}
