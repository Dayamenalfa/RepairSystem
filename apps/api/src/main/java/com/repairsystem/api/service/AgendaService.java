package com.repairsystem.api.service;

import com.repairsystem.api.domain.ConfiguracionTaller;
import com.repairsystem.api.domain.Dispositivo;
import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.GrupoEstado;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.presentation.dto.CalendarioDtos.DisponibilidadResponse;
import com.repairsystem.api.presentation.dto.CalendarioDtos.EventoCalendarioResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Agenda del taller (RF-011, D-06). Las órdenes sin terminar se atienden una detrás de otra: primero las de
 * mayor prioridad y, a igual prioridad, las que ingresaron antes. Cada una ocupa sus horas estimadas dentro
 * del horario del taller, y la fecha de entrega estimada es el momento en que termina su último minuto.
 */
@Service
public class AgendaService {

    /** Órdenes que ocupan agenda: las que están por empezar o en proceso (no las terminadas ni canceladas). */
    static final List<EstadoOrden> ESTADOS_ACTIVOS = estadosActivos();

    private static final int MAX_HORAS_CONSULTA = 500;

    private final OrdenReparacionRepository ordenes;
    private final ConfiguracionService configuracion;

    public AgendaService(OrdenReparacionRepository ordenes, ConfiguracionService configuracion) {
        this.ordenes = ordenes;
        this.configuracion = configuracion;
    }

    /** Recalcula inicio y entrega de todas las órdenes activas. Se llama cada vez que la cola cambia. */
    @Transactional
    public void replanificar() {
        replanificar(configuracion.delTaller(), Instant.now());
    }

    void replanificar(ConfiguracionTaller config, Instant ahora) {
        List<OrdenReparacion> activas = new ArrayList<>(ordenes.findByEstadoIn(ESTADOS_ACTIVOS));
        Comparator<OrdenReparacion> turno = Comparator
                .comparingInt((OrdenReparacion o) -> o.getPrioridad().ordinal()).reversed()
                .thenComparing(OrdenReparacion::getFechaIngreso)
                .thenComparing(OrdenReparacion::getId, Comparator.nullsLast(Comparator.<Long>naturalOrder()));
        activas.sort(turno);

        long acumulado = 0;
        for (OrdenReparacion o : activas) {
            long minutos = PlanificadorEntrega.minutosDe(o.getHorasEstimadas());
            if (minutos <= 0) {
                // Sin horas estimadas no se puede prometer fecha: no ocupa agenda.
                o.setFechaInicioProgramada(null);
                o.setFechaEntregaEstimada(null);
                continue;
            }
            // El primer minuto de este trabajo termina cuando se completan (acumulado + 1) minutos de cola.
            Instant inicio = calcular(config, ahora, acumulado + 1).minus(1, ChronoUnit.MINUTES);
            acumulado += minutos;
            o.setFechaInicioProgramada(inicio);
            o.setFechaEntregaEstimada(calcular(config, ahora, acumulado));
        }
    }

    /** Fecha en que quedaría lista una reparación nueva: las horas ya comprometidas más las suyas. */
    @Transactional(readOnly = true)
    public Instant fechaParaNuevoTrabajo(ConfiguracionTaller config, BigDecimal horas, Instant desde) {
        BigDecimal pendientes = ordenes.sumarHorasEstimadas(ESTADOS_ACTIVOS);
        BigDecimal total = (pendientes == null ? BigDecimal.ZERO : pendientes).add(horas);
        return calcular(config, desde, PlanificadorEntrega.minutosDe(total));
    }

    @Transactional(readOnly = true)
    public DisponibilidadResponse disponibilidad(BigDecimal horas) {
        if (horas == null || horas.signum() <= 0 || horas.compareTo(new BigDecimal(MAX_HORAS_CONSULTA)) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Indica las horas de trabajo, mayores que 0 y hasta " + MAX_HORAS_CONSULTA);
        }
        return new DisponibilidadResponse(horas, fechaParaNuevoTrabajo(configuracion.delTaller(), horas, Instant.now()));
    }

    /** Trabajos de la agenda que se cruzan con el rango, en el orden en que se atenderán. */
    @Transactional(readOnly = true)
    public List<EventoCalendarioResponse> calendario(LocalDate desde, LocalDate hasta) {
        if (hasta.isBefore(desde)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La fecha 'hasta' no puede ser anterior a 'desde'");
        }
        Instant inicioRango = desde.atStartOfDay(PlanificadorEntrega.ZONA).toInstant();
        Instant finRango = hasta.plusDays(1).atStartOfDay(PlanificadorEntrega.ZONA).toInstant();
        return ordenes.findByEstadoIn(ESTADOS_ACTIVOS).stream()
                .filter(o -> o.getFechaInicioProgramada() != null && o.getFechaEntregaEstimada() != null)
                .filter(o -> o.getFechaInicioProgramada().isBefore(finRango)
                        && !o.getFechaEntregaEstimada().isBefore(inicioRango))
                .sorted(Comparator
                        .comparing(OrdenReparacion::getFechaInicioProgramada)
                        .thenComparing(Comparator
                                .comparingInt((OrdenReparacion o) -> o.getPrioridad().ordinal()).reversed()))
                .map(AgendaService::evento)
                .toList();
    }

    private static EventoCalendarioResponse evento(OrdenReparacion o) {
        Dispositivo d = o.getDispositivo();
        var usuario = d.getCliente().getUsuario();
        return new EventoCalendarioResponse(
                o.getId(), o.getCodigoSeguimiento(), d.getMarca() + " " + d.getModelo(),
                usuario.getNombres() + " " + usuario.getApellidos(),
                o.getFechaInicioProgramada(), o.getFechaEntregaEstimada(), o.getPrioridad(), o.getEstado());
    }

    private static Instant calcular(ConfiguracionTaller c, Instant desde, long minutos) {
        return PlanificadorEntrega.calcularMinutos(
                desde, minutos, c.getHorasPorDia(), ConfiguracionService.diasLaborales(c),
                c.getHoraInicio(), c.getHoraFin(), PlanificadorEntrega.ZONA);
    }

    private static List<EstadoOrden> estadosActivos() {
        List<EstadoOrden> activos = new ArrayList<>(EstadoOrden.delGrupo(GrupoEstado.NO_INICIADA));
        activos.addAll(EstadoOrden.delGrupo(GrupoEstado.EN_PROCESO));
        return List.copyOf(activos);
    }
}
