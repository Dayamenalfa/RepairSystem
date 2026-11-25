package com.repairsystem.api.repository;

import com.repairsystem.api.domain.MaterialOrden;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MaterialOrdenRepository extends JpaRepository<MaterialOrden, Long> {

    List<MaterialOrden> findByOrdenIdOrderByFechaAscIdAsc(Long ordenId);

}
