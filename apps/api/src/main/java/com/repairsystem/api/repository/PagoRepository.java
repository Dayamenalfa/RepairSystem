package com.repairsystem.api.repository;

import com.repairsystem.api.domain.Pago;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    List<Pago> findByOrdenIdOrderByFechaAscIdAsc(Long ordenId);

}
