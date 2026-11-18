package com.repairsystem.api.repository;

import com.repairsystem.api.domain.OrdenEstadoHistorial;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrdenEstadoHistorialRepository extends JpaRepository<OrdenEstadoHistorial, Long> {

    List<OrdenEstadoHistorial> findByOrdenIdOrderByFechaAscIdAsc(Long ordenId);
}
