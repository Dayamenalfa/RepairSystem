package com.repairsystem.api.repository;

import com.repairsystem.api.domain.FotoOrden;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FotoOrdenRepository extends JpaRepository<FotoOrden, Long> {

    List<FotoOrden> findByOrdenIdOrderByFechaCargaAscIdAsc(Long ordenId);

    long countByOrdenId(Long ordenId);
}
