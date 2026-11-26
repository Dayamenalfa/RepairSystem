package com.repairsystem.api.repository;

import com.repairsystem.api.domain.CodigoRecuperacion;
import com.repairsystem.api.domain.EstadoCodigo;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CodigoRecuperacionRepository extends JpaRepository<CodigoRecuperacion, Long> {

    Optional<CodigoRecuperacion> findFirstByUsuarioIdOrderByIdDesc(Long usuarioId);

    Optional<CodigoRecuperacion> findFirstByUsuarioIdAndEstadoOrderByIdDesc(Long usuarioId, EstadoCodigo estado);

    List<CodigoRecuperacion> findByUsuarioIdAndEstado(Long usuarioId, EstadoCodigo estado);
}
