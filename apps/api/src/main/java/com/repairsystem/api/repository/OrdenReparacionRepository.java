package com.repairsystem.api.repository;

import com.repairsystem.api.domain.OrdenReparacion;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrdenReparacionRepository extends JpaRepository<OrdenReparacion, Long> {

    boolean existsByDispositivoId(Long dispositivoId);

    boolean existsByCodigoSeguimiento(String codigo);

    Optional<OrdenReparacion> findByCodigoSeguimiento(String codigo);
}
