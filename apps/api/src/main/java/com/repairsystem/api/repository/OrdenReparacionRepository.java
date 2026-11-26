package com.repairsystem.api.repository;

import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.OrdenReparacion;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrdenReparacionRepository extends JpaRepository<OrdenReparacion, Long> {

    boolean existsByDispositivoId(Long dispositivoId);

    boolean existsByCodigoSeguimiento(String codigo);

    Optional<OrdenReparacion> findByCodigoSeguimiento(String codigo);

    Optional<OrdenReparacion> findByCotizacionId(Long cotizacionId);

    List<OrdenReparacion> findByEstadoIn(Collection<EstadoOrden> estados);

    long countByEstado(EstadoOrden estado);

    /** Órdenes que ingresaron en el intervalo [desde, hasta). */
    @Query("select o from OrdenReparacion o where o.fechaIngreso >= :desde and o.fechaIngreso < :hasta")
    List<OrdenReparacion> ingresadasEntre(@Param("desde") Instant desde, @Param("hasta") Instant hasta);

    /** Órdenes que se entregaron en el intervalo [desde, hasta). */
    @Query("select o from OrdenReparacion o where o.fechaEntrega >= :desde and o.fechaEntrega < :hasta")
    List<OrdenReparacion> entregadasEntre(@Param("desde") Instant desde, @Param("hasta") Instant hasta);

    /** Órdenes en los estados dados con entrega estimada en el intervalo [desde, hasta). */
    @Query("""
            select o from OrdenReparacion o
            where o.estado in :estados and o.fechaEntregaEstimada >= :desde and o.fechaEntregaEstimada < :hasta
            """)
    List<OrdenReparacion> programadasEntre(
            @Param("estados") Collection<EstadoOrden> estados,
            @Param("desde") Instant desde, @Param("hasta") Instant hasta);

    /** Suma de horas estimadas de las órdenes en los estados dados. Es null si no hay ninguna. */
    @Query("select sum(o.horasEstimadas) from OrdenReparacion o where o.estado in :estados")
    BigDecimal sumarHorasEstimadas(@Param("estados") Collection<EstadoOrden> estados);
}
