package com.repairsystem.api.repository;

import com.repairsystem.api.domain.Dispositivo;
import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.OrdenReparacion;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

/** Búsqueda de órdenes con filtros opcionales (Criteria API, para no depender de parámetros nulos en JPQL). */
@Repository
public class OrdenBusquedaRepository {

    @PersistenceContext
    private EntityManager em;

    public Page<OrdenReparacion> buscar(OrdenFiltro filtro, Pageable pageable) {
        CriteriaBuilder cb = em.getCriteriaBuilder();

        CriteriaQuery<OrdenReparacion> consulta = cb.createQuery(OrdenReparacion.class);
        Root<OrdenReparacion> o = consulta.from(OrdenReparacion.class);
        Join<OrdenReparacion, Dispositivo> d = o.join("dispositivo");
        consulta.select(o)
                .where(condiciones(cb, o, d, filtro).toArray(new Predicate[0]))
                .orderBy(cb.desc(o.get("fechaIngreso")));
        List<OrdenReparacion> contenido = em.createQuery(consulta)
                .setFirstResult((int) pageable.getOffset())
                .setMaxResults(pageable.getPageSize())
                .getResultList();

        CriteriaQuery<Long> conteo = cb.createQuery(Long.class);
        Root<OrdenReparacion> o2 = conteo.from(OrdenReparacion.class);
        Join<OrdenReparacion, Dispositivo> d2 = o2.join("dispositivo");
        conteo.select(cb.count(o2)).where(condiciones(cb, o2, d2, filtro).toArray(new Predicate[0]));
        Long total = em.createQuery(conteo).getSingleResult();

        return new PageImpl<>(contenido, pageable, total);
    }

    private List<Predicate> condiciones(
            CriteriaBuilder cb, Root<OrdenReparacion> o, Join<OrdenReparacion, Dispositivo> d, OrdenFiltro f) {
        List<Predicate> ps = new ArrayList<>();
        if (f.estado() != null) {
            ps.add(cb.equal(o.get("estado"), f.estado()));
        }
        if (f.grupo() != null) {
            List<EstadoOrden> estados = EstadoOrden.delGrupo(f.grupo());
            ps.add(o.get("estado").in(estados));
        }
        if (f.prioridad() != null) {
            ps.add(cb.equal(o.get("prioridad"), f.prioridad()));
        }
        if (f.dispositivoId() != null) {
            ps.add(cb.equal(d.get("id"), f.dispositivoId()));
        }
        if (f.clienteId() != null) {
            ps.add(cb.equal(d.get("cliente").get("id"), f.clienteId()));
        }
        if (f.desde() != null) {
            ps.add(cb.greaterThanOrEqualTo(o.<Instant>get("fechaIngreso"), f.desde()));
        }
        if (f.hasta() != null) {
            ps.add(cb.lessThanOrEqualTo(o.<Instant>get("fechaIngreso"), f.hasta()));
        }
        return ps;
    }
}
