package com.repairsystem.api.repository;

import com.repairsystem.api.domain.Pago;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    List<Pago> findByOrdenIdOrderByFechaAscIdAsc(Long ordenId);

    /** Abonos recibidos en el intervalo [desde, hasta). */
    @Query("select p from Pago p where p.fecha >= :desde and p.fecha < :hasta")
    List<Pago> entre(@Param("desde") Instant desde, @Param("hasta") Instant hasta);

}
