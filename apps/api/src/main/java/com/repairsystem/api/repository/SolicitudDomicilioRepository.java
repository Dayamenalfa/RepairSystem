package com.repairsystem.api.repository;

import com.repairsystem.api.domain.EstadoDomicilio;
import com.repairsystem.api.domain.SolicitudDomicilio;
import com.repairsystem.api.domain.TipoDomicilio;
import java.util.Collection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SolicitudDomicilioRepository extends JpaRepository<SolicitudDomicilio, Long> {

    Page<SolicitudDomicilio> findAllByOrderByFechaCreacionDescIdDesc(Pageable pageable);

    Page<SolicitudDomicilio> findByEstadoOrderByFechaCreacionDescIdDesc(EstadoDomicilio estado, Pageable pageable);

    Page<SolicitudDomicilio> findByClienteIdOrderByFechaCreacionDescIdDesc(Long clienteId, Pageable pageable);

    Page<SolicitudDomicilio> findByClienteIdAndEstadoOrderByFechaCreacionDescIdDesc(
            Long clienteId, EstadoDomicilio estado, Pageable pageable);

    long countByEstado(EstadoDomicilio estado);

    boolean existsByOrdenIdAndTipoAndEstadoIn(Long ordenId, TipoDomicilio tipo, Collection<EstadoDomicilio> estados);
}
