package com.repairsystem.api.repository;

import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.Verificacion;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TecnicoRepository extends JpaRepository<Tecnico, Long> {

    boolean existsByDocumento(String documento);

    Optional<Tecnico> findByUsuarioId(Long usuarioId);

    /** El taller de la versión inicial (D-02): el técnico aprobado más antiguo. */
    Optional<Tecnico> findFirstByVerificacionOrderByIdAsc(Verificacion verificacion);

    Page<Tecnico> findByVerificacion(Verificacion verificacion, Pageable pageable);

    List<Tecnico> findAllByVerificacion(Verificacion verificacion);
}
