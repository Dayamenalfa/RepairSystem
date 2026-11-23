package com.repairsystem.api.repository;

import com.repairsystem.api.domain.Material;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MaterialRepository extends JpaRepository<Material, Long> {

    /** El parámetro llega ya en minúsculas y con %. */
    @Query("""
            select m from Material m
            where lower(m.nombre) like :q or lower(m.categoria) like :q
            order by m.nombre
            """)
    Page<Material> buscar(@Param("q") String q, Pageable pageable);

    /** Materiales activos que llegaron o bajaron del stock mínimo. */
    @Query("select m from Material m where m.activo = true and m.stock <= m.stockMinimo order by m.nombre")
    List<Material> alertas();

}
