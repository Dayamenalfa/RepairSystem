package com.repairsystem.api.service;

import com.repairsystem.api.domain.CompraMaterial;
import com.repairsystem.api.domain.EstadoCotizacion;
import com.repairsystem.api.domain.EstadoDomicilio;
import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.GrupoEstado;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.Pago;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.presentation.dto.EstadisticasDtos.Calificacion;
import com.repairsystem.api.presentation.dto.EstadisticasDtos.CargaTrabajoResponse;
import com.repairsystem.api.presentation.dto.EstadisticasDtos.DiaCarga;
import com.repairsystem.api.presentation.dto.EstadisticasDtos.DiaFinanzas;
import com.repairsystem.api.presentation.dto.EstadisticasDtos.FinanzasResponse;
import com.repairsystem.api.presentation.dto.EstadisticasDtos.Periodo;
import com.repairsystem.api.presentation.dto.EstadisticasDtos.ProyectosResponse;
import com.repairsystem.api.presentation.dto.EstadisticasDtos.ResumenResponse;
import com.repairsystem.api.presentation.dto.EstadisticasDtos.SatisfaccionResponse;
import com.repairsystem.api.repository.CompraMaterialRepository;
import com.repairsystem.api.repository.CotizacionRepository;
import com.repairsystem.api.repository.MaterialRepository;
import com.repairsystem.api.repository.MensajeRepository;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import com.repairsystem.api.repository.PagoRepository;
import com.repairsystem.api.repository.ResenaRepository;
import com.repairsystem.api.repository.SolicitudDomicilioRepository;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Estadísticas del técnico (RF-017). Los días se cuentan en la zona horaria del taller. */
@Service
public class EstadisticasService {

    private static final BigDecimal CERO = BigDecimal.ZERO.setScale(2);

    private final OrdenReparacionRepository ordenes;
    private final MaterialRepository materiales;
    private final ResenaRepository resenas;
    private final SolicitudDomicilioRepository domicilios;
    private final CotizacionRepository cotizaciones;
    private final MensajeRepository mensajes;
    private final PagoRepository pagos;
    private final CompraMaterialRepository compras;

    public EstadisticasService(
            OrdenReparacionRepository ordenes, MaterialRepository materiales, ResenaRepository resenas,
            SolicitudDomicilioRepository domicilios, CotizacionRepository cotizaciones, MensajeRepository mensajes,
            PagoRepository pagos, CompraMaterialRepository compras) {
        this.ordenes = ordenes;
        this.materiales = materiales;
        this.resenas = resenas;
        this.domicilios = domicilios;
        this.cotizaciones = cotizaciones;
        this.mensajes = mensajes;
        this.pagos = pagos;
        this.compras = compras;
    }

    private static LocalDate hoy() {
        return LocalDate.now(PlanificadorEntrega.ZONA);
    }

    // ---- resumen ----

    @Transactional(readOnly = true)
    public ResumenResponse resumen() {
        return resumen(hoy());
    }

    ResumenResponse resumen(LocalDate hoy) {
        List<OrdenReparacion> activas = ordenes.findByEstadoIn(AgendaService.ESTADOS_ACTIVOS);
        long enProceso = activas.stream().filter(o -> o.getEstado().getGrupo() == GrupoEstado.EN_PROCESO).count();
        long noIniciadas = activas.stream().filter(o -> o.getEstado().getGrupo() == GrupoEstado.NO_INICIADA).count();
        long entregasHoy = activas.stream()
                .filter(o -> o.getFechaEntregaEstimada() != null && dia(o.getFechaEntregaEstimada()).equals(hoy))
                .count();
        return new ResumenResponse(
                enProceso, noIniciadas, entregasHoy,
                materiales.alertas().size(),
                ResenaService.promedioRedondeado(resenas.promedio()),
                resenas.count(),
                domicilios.countByEstado(EstadoDomicilio.PENDIENTE),
                cotizaciones.countByEstado(EstadoCotizacion.PENDIENTE_REVISION),
                mensajes.countByRemitenteRolAndLeidoFalse(Rol.CLIENTE));
    }

    // ---- carga de trabajo ----

    @Transactional(readOnly = true)
    public CargaTrabajoResponse cargaTrabajo(Periodo periodo) {
        return cargaTrabajo(periodo, hoy());
    }

    CargaTrabajoResponse cargaTrabajo(Periodo periodo, LocalDate hoy) {
        LocalDate desde = inicio(periodo, hoy);
        LocalDate hasta = fin(periodo, hoy);
        Instant ini = inicioDelDia(desde);
        Instant tope = inicioDelDia(hasta.plusDays(1));

        Map<LocalDate, long[]> conteo = new TreeMap<>();
        Map<LocalDate, BigDecimal> horas = new TreeMap<>();
        for (LocalDate d = desde; !d.isAfter(hasta); d = d.plusDays(1)) {
            conteo.put(d, new long[2]);
            horas.put(d, BigDecimal.ZERO);
        }
        for (OrdenReparacion o : ordenes.ingresadasEntre(ini, tope)) {
            conteo.get(dia(o.getFechaIngreso()))[0]++;
        }
        for (OrdenReparacion o : ordenes.entregadasEntre(ini, tope)) {
            conteo.get(dia(o.getFechaEntrega()))[1]++;
        }
        for (OrdenReparacion o : ordenes.programadasEntre(AgendaService.ESTADOS_ACTIVOS, ini, tope)) {
            horas.merge(dia(o.getFechaEntregaEstimada()), o.getHorasEstimadas(), BigDecimal::add);
        }

        List<DiaCarga> dias = new ArrayList<>();
        long ingresadas = 0;
        long entregadas = 0;
        BigDecimal totalHoras = BigDecimal.ZERO;
        for (Map.Entry<LocalDate, long[]> e : conteo.entrySet()) {
            BigDecimal h = horas.get(e.getKey());
            dias.add(new DiaCarga(e.getKey(), e.getValue()[0], e.getValue()[1], h));
            ingresadas += e.getValue()[0];
            entregadas += e.getValue()[1];
            totalHoras = totalHoras.add(h);
        }
        return new CargaTrabajoResponse(periodo, desde, hasta, dias, ingresadas, entregadas, totalHoras);
    }

    // ---- proyectos ----

    @Transactional(readOnly = true)
    public ProyectosResponse proyectos() {
        Map<EstadoOrden, Long> porEstado = new EnumMap<>(EstadoOrden.class);
        Map<GrupoEstado, Long> porGrupo = new EnumMap<>(GrupoEstado.class);
        long total = 0;
        for (EstadoOrden e : EstadoOrden.values()) {
            long n = ordenes.countByEstado(e);
            porEstado.put(e, n);
            porGrupo.merge(e.getGrupo(), n, Long::sum);
            total += n;
        }
        return new ProyectosResponse(
                porGrupo.getOrDefault(GrupoEstado.NO_INICIADA, 0L), porGrupo.getOrDefault(GrupoEstado.EN_PROCESO, 0L),
                porGrupo.getOrDefault(GrupoEstado.TERMINADA, 0L), porGrupo.getOrDefault(GrupoEstado.CANCELADA, 0L),
                total, porEstado);
    }

    // ---- satisfacción ----

    @Transactional(readOnly = true)
    public SatisfaccionResponse satisfaccion() {
        List<Calificacion> distribucion = new ArrayList<>();
        for (int estrellas = 1; estrellas <= 5; estrellas++) {
            distribucion.add(new Calificacion(estrellas, resenas.countByCalificacion((short) estrellas)));
        }
        return new SatisfaccionResponse(ResenaService.promedioRedondeado(resenas.promedio()), resenas.count(), distribucion);
    }

    // ---- finanzas ----

    @Transactional(readOnly = true)
    public FinanzasResponse finanzas(Periodo periodo) {
        return finanzas(periodo, hoy());
    }

    FinanzasResponse finanzas(Periodo periodo, LocalDate hoy) {
        LocalDate desde = inicio(periodo, hoy);
        LocalDate hasta = fin(periodo, hoy);
        Instant ini = inicioDelDia(desde);
        Instant tope = inicioDelDia(hasta.plusDays(1));

        Map<LocalDate, BigDecimal> ingresos = new TreeMap<>();
        Map<LocalDate, BigDecimal> gastos = new TreeMap<>();
        for (LocalDate d = desde; !d.isAfter(hasta); d = d.plusDays(1)) {
            ingresos.put(d, CERO);
            gastos.put(d, CERO);
        }
        for (Pago p : pagos.entre(ini, tope)) {
            ingresos.merge(dia(p.getFecha()), p.getMonto(), BigDecimal::add);
        }
        for (CompraMaterial c : compras.entre(ini, tope)) {
            gastos.merge(dia(c.getFecha()), c.getCostoTotal(), BigDecimal::add);
        }

        List<DiaFinanzas> dias = new ArrayList<>();
        BigDecimal totalIngresos = CERO;
        BigDecimal totalGastos = CERO;
        for (LocalDate d : ingresos.keySet()) {
            dias.add(new DiaFinanzas(d, ingresos.get(d), gastos.get(d)));
            totalIngresos = totalIngresos.add(ingresos.get(d));
            totalGastos = totalGastos.add(gastos.get(d));
        }
        return new FinanzasResponse(periodo, desde, hasta, dias, totalIngresos, totalGastos,
                totalIngresos.subtract(totalGastos));
    }

    // ---- auxiliares ----

    static LocalDate inicio(Periodo periodo, LocalDate hoy) {
        return periodo == Periodo.MES
                ? hoy.withDayOfMonth(1)
                : hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    static LocalDate fin(Periodo periodo, LocalDate hoy) {
        return periodo == Periodo.MES
                ? hoy.with(TemporalAdjusters.lastDayOfMonth())
                : hoy.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
    }

    private static LocalDate dia(Instant instante) {
        return instante.atZone(PlanificadorEntrega.ZONA).toLocalDate();
    }

    private static Instant inicioDelDia(LocalDate dia) {
        return dia.atStartOfDay(PlanificadorEntrega.ZONA).toInstant();
    }
}
