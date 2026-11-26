package com.repairsystem.api.repository;

import com.repairsystem.api.domain.Cotizacion;
import com.repairsystem.api.domain.EstadoCotizacion;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CotizacionRepository extends JpaRepository<Cotizacion, Long> {

    long countByEstado(EstadoCotizacion estado);

    Page<Cotizacion> findAllByOrderByFechaCreacionDescIdDesc(Pageable pageable);

    Page<Cotizacion> findByEstadoOrderByFechaCreacionDescIdDesc(EstadoCotizacion estado, Pageable pageable);

    Page<Cotizacion> findByClienteIdOrderByFechaCreacionDescIdDesc(Long clienteId, Pageable pageable);

    Page<Cotizacion> findByClienteIdAndEstadoOrderByFechaCreacionDescIdDesc(
            Long clienteId, EstadoCotizacion estado, Pageable pageable);

    /** Pasa a VENCIDA las cotizaciones COTIZADA cuya vigencia ya terminó. Devuelve cuántas cambió. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Cotizacion c set c.estado = com.repairsystem.api.domain.EstadoCotizacion.VENCIDA
            where c.estado = com.repairsystem.api.domain.EstadoCotizacion.COTIZADA and c.vigenteHasta < :ahora
            """)
    int vencerAntesDe(@Param("ahora") Instant ahora);
}
