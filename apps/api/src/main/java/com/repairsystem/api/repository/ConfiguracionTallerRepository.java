package com.repairsystem.api.repository;

import com.repairsystem.api.domain.ConfiguracionTaller;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConfiguracionTallerRepository extends JpaRepository<ConfiguracionTaller, Long> {

    Optional<ConfiguracionTaller> findByTecnicoId(Long tecnicoId);
}
