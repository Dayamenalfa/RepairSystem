package com.repairsystem.api.repository;

import com.repairsystem.api.domain.Resena;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ResenaRepository extends JpaRepository<Resena, Long> {

    Optional<Resena> findByOrdenId(Long ordenId);

    boolean existsByOrdenId(Long ordenId);

    long countByCalificacion(short calificacion);

    List<Resena> findTop100ByOrderByFechaDescIdDesc();

    /** Promedio de calificaciones. Es null si todavía no hay reseñas. */
    @Query("select avg(r.calificacion) from Resena r")
    Double promedio();
}
