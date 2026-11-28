package com.repairsystem.api.repository;

import com.repairsystem.api.domain.ServicioCatalogo;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServicioCatalogoRepository extends JpaRepository<ServicioCatalogo, Long> {

    List<ServicioCatalogo> findByActivoTrueOrderByMarcaAscModeloAscProblemaAsc();

    List<ServicioCatalogo> findAllByOrderByMarcaAscModeloAscProblemaAsc();
}
