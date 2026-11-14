package com.repairsystem.api.repository;

import com.repairsystem.api.domain.CertificadoTecnico;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CertificadoTecnicoRepository extends JpaRepository<CertificadoTecnico, Long> {

    Optional<CertificadoTecnico> findFirstByTecnicoIdOrderByFechaCargaDesc(Long tecnicoId);

}
