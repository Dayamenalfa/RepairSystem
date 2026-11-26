package com.repairsystem.api.repository;

import com.repairsystem.api.domain.CompraMaterial;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CompraMaterialRepository extends JpaRepository<CompraMaterial, Long> {

    /** Compras de materiales hechas en el intervalo [desde, hasta). */
    @Query("select c from CompraMaterial c where c.fecha >= :desde and c.fecha < :hasta")
    List<CompraMaterial> entre(@Param("desde") Instant desde, @Param("hasta") Instant hasta);


}
