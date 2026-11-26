package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.repairsystem.api.domain.Cliente;
import com.repairsystem.api.domain.CompraMaterial;
import com.repairsystem.api.domain.EstadoCotizacion;
import com.repairsystem.api.domain.EstadoDomicilio;
import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.Material;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.Pago;
import com.repairsystem.api.domain.Prioridad;
import com.repairsystem.api.domain.Rol;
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
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.Test;

class EstadisticasServiceTest {

    // Jueves. Su semana va del lunes 23 al domingo 29 de noviembre de 2026.
    private static final LocalDate HOY = LocalDate.of(2026, 11, 26);

    private final OrdenReparacionRepository ordenes = mock(OrdenReparacionRepository.class);
    private final MaterialRepository materiales = mock(MaterialRepository.class);
    private final ResenaRepository resenas = mock(ResenaRepository.class);
    private final SolicitudDomicilioRepository domicilios = mock(SolicitudDomicilioRepository.class);
    private final CotizacionRepository cotizaciones = mock(CotizacionRepository.class);
    private final MensajeRepository mensajes = mock(MensajeRepository.class);
    private final PagoRepository pagos = mock(PagoRepository.class);
    private final CompraMaterialRepository compras = mock(CompraMaterialRepository.class);
    private final EstadisticasService servicio = new EstadisticasService(
            ordenes, materiales, resenas, domicilios, cotizaciones, mensajes, pagos, compras);

    private final Cliente cliente = TestDatos.cliente(5L, 10L);
    private final List<OrdenReparacion> todas = new ArrayList<>();
    private final List<Pago> losPagos = new ArrayList<>();
    private final List<CompraMaterial> lasCompras = new ArrayList<>();

    EstadisticasServiceTest() {
        // Sin reseñas la base devuelve null; Mockito, por su cuenta, devolvería 0.0 para un Double.
        when(resenas.promedio()).thenReturn(null);
        when(ordenes.findByEstadoIn(any(Collection.class))).thenAnswer(i -> {
            Collection<EstadoOrden> estados = i.getArgument(0);
            return todas.stream().filter(o -> estados.contains(o.getEstado())).toList();
        });
        when(ordenes.countByEstado(any(EstadoOrden.class))).thenAnswer(i -> {
            EstadoOrden e = i.getArgument(0);
            return todas.stream().filter(o -> o.getEstado() == e).count();
        });
        when(ordenes.ingresadasEntre(any(Instant.class), any(Instant.class))).thenAnswer(i -> {
            Instant desde = i.getArgument(0);
            Instant hasta = i.getArgument(1);
            return todas.stream().filter(o -> dentro(o.getFechaIngreso(), desde, hasta)).toList();
        });
        when(ordenes.entregadasEntre(any(Instant.class), any(Instant.class))).thenAnswer(i -> {
            Instant desde = i.getArgument(0);
            Instant hasta = i.getArgument(1);
            return todas.stream().filter(o -> dentro(o.getFechaEntrega(), desde, hasta)).toList();
        });
        when(ordenes.programadasEntre(any(Collection.class), any(Instant.class), any(Instant.class))).thenAnswer(i -> {
            Collection<EstadoOrden> estados = i.getArgument(0);
            Instant desde = i.getArgument(1);
            Instant hasta = i.getArgument(2);
            return todas.stream()
                    .filter(o -> estados.contains(o.getEstado()) && dentro(o.getFechaEntregaEstimada(), desde, hasta))
                    .toList();
        });
        when(pagos.entre(any(Instant.class), any(Instant.class))).thenAnswer(i -> {
            Instant desde = i.getArgument(0);
            Instant hasta = i.getArgument(1);
            return losPagos.stream().filter(p -> dentro(p.getFecha(), desde, hasta)).toList();
        });
        when(compras.entre(any(Instant.class), any(Instant.class))).thenAnswer(i -> {
            Instant desde = i.getArgument(0);
            Instant hasta = i.getArgument(1);
            return lasCompras.stream().filter(c -> dentro(c.getFecha(), desde, hasta)).toList();
        });
    }

    private static boolean dentro(Instant t, Instant desde, Instant hasta) {
        return t != null && !t.isBefore(desde) && t.isBefore(hasta);
    }

    private OrdenReparacion orden(long id, EstadoOrden estado, String horas) {
        OrdenReparacion o = TestDatos.orden(id, cliente, estado, Prioridad.NORMAL, horas);
        todas.add(o);
        return o;
    }

    private static Pago pago(String fecha, String monto) {
        Pago p = new Pago();
        p.setFecha(Instant.parse(fecha));
        p.setMonto(new BigDecimal(monto));
        return p;
    }

    private static CompraMaterial compra(String fecha, String costo) {
        CompraMaterial c = new CompraMaterial();
        c.setFecha(Instant.parse(fecha));
        c.setCostoTotal(new BigDecimal(costo));
        return c;
    }

    // ---- resumen ----

    @Test
    void elResumenCuentaLoQueHayPorHacer() {
        orden(1, EstadoOrden.RECIBIDO, "1");
        orden(2, EstadoOrden.RECIBIDO, "1");
        orden(3, EstadoOrden.EN_REPARACION, "1");
        orden(4, EstadoOrden.EN_DIAGNOSTICO, "1");
        orden(5, EstadoOrden.ENTREGADO, "1");
        orden(6, EstadoOrden.CANCELADO, "1");
        // Entrega hoy 26 nov (10:00 en Bogotá = 15:00 UTC) y mañana.
        todas.get(2).setFechaEntregaEstimada(Instant.parse("2026-11-26T15:00:00Z"));
        todas.get(3).setFechaEntregaEstimada(Instant.parse("2026-11-27T15:00:00Z"));
        // Una orden ya entregada no cuenta aunque su fecha estimada sea hoy.
        todas.get(4).setFechaEntregaEstimada(Instant.parse("2026-11-26T15:00:00Z"));
        when(materiales.alertas()).thenReturn(List.of(new Material(), new Material()));
        when(resenas.promedio()).thenReturn(4.25);
        when(resenas.count()).thenReturn(8L);
        when(domicilios.countByEstado(EstadoDomicilio.PENDIENTE)).thenReturn(3L);
        when(cotizaciones.countByEstado(EstadoCotizacion.PENDIENTE_REVISION)).thenReturn(4L);
        when(mensajes.countByRemitenteRolAndLeidoFalse(Rol.CLIENTE)).thenReturn(5L);

        ResumenResponse r = servicio.resumen(HOY);

        assertEquals(2, r.ordenesEnProceso());
        assertEquals(2, r.ordenesNoIniciadas());
        assertEquals(1, r.entregasHoy());
        assertEquals(2, r.alertasStock());
        assertEquals(new BigDecimal("4.3"), r.satisfaccionPromedio());
        assertEquals(8, r.totalResenas());
        assertEquals(3, r.domiciliosPendientes());
        assertEquals(4, r.cotizacionesPorRevisar());
        assertEquals(5, r.mensajesSinLeer());
    }

    @Test
    void elResumenSinDatosEsTodoCeroYSinPromedio() {
        ResumenResponse r = servicio.resumen(HOY);

        assertEquals(0, r.ordenesEnProceso());
        assertEquals(0, r.entregasHoy());
        assertNull(r.satisfaccionPromedio());
        assertEquals(0, r.mensajesSinLeer());
    }

    @Test
    void laEntregaDeHoyUsaElDiaDelTallerNoElDiaUtc() {
        // 27 nov 02:00 UTC = 26 nov 21:00 en Bogotá: sigue siendo "hoy".
        orden(1, EstadoOrden.EN_REPARACION, "1").setFechaEntregaEstimada(Instant.parse("2026-11-27T02:00:00Z"));

        assertEquals(1, servicio.resumen(HOY).entregasHoy());
    }

    // ---- carga de trabajo ----

    @Test
    void laSemanaVaDeLunesADomingoYTraeTodosLosDias() {
        CargaTrabajoResponse r = servicio.cargaTrabajo(Periodo.SEMANA, HOY);

        assertEquals(LocalDate.of(2026, 11, 23), r.desde());
        assertEquals(LocalDate.of(2026, 11, 29), r.hasta());
        assertEquals(7, r.dias().size());
        assertEquals(LocalDate.of(2026, 11, 23), r.dias().get(0).fecha());
        assertEquals(LocalDate.of(2026, 11, 29), r.dias().get(6).fecha());
        assertEquals(0, r.totalIngresadas());
        assertEquals(0, BigDecimal.ZERO.compareTo(r.totalHorasProgramadas()));
    }

    @Test
    void elMesTraeDesdeElPrimeroHastaElUltimoDia() {
        CargaTrabajoResponse r = servicio.cargaTrabajo(Periodo.MES, HOY);

        assertEquals(LocalDate.of(2026, 11, 1), r.desde());
        assertEquals(LocalDate.of(2026, 11, 30), r.hasta());
        assertEquals(30, r.dias().size());
    }

    @Test
    void laCargaCuentaIngresosEntregasYHorasPorDia() {
        // Lunes 23 y viernes 27 de la semana (hora de Bogotá).
        orden(1, EstadoOrden.RECIBIDO, "2").setFechaIngreso(Instant.parse("2026-11-23T15:00:00Z"));
        // 24 nov 03:00 UTC = lunes 23, 22:00 en Bogotá: cuenta como lunes.
        orden(2, EstadoOrden.RECIBIDO, "1.5").setFechaIngreso(Instant.parse("2026-11-24T03:00:00Z"));
        // Anterior a la semana: no cuenta.
        orden(3, EstadoOrden.RECIBIDO, "1").setFechaIngreso(Instant.parse("2026-11-20T15:00:00Z"));
        OrdenReparacion entregada = orden(4, EstadoOrden.ENTREGADO, "1");
        entregada.setFechaIngreso(Instant.parse("2026-11-10T15:00:00Z"));
        entregada.setFechaEntrega(Instant.parse("2026-11-25T15:00:00Z"));
        // Horas: dos órdenes activas el viernes, una cancelada que no debe sumar.
        todas.get(0).setFechaEntregaEstimada(Instant.parse("2026-11-27T15:00:00Z"));
        todas.get(1).setFechaEntregaEstimada(Instant.parse("2026-11-27T20:00:00Z"));
        orden(5, EstadoOrden.CANCELADO, "9").setFechaEntregaEstimada(Instant.parse("2026-11-27T15:00:00Z"));

        CargaTrabajoResponse r = servicio.cargaTrabajo(Periodo.SEMANA, HOY);

        DiaCarga lunes = r.dias().get(0);
        assertEquals(2, lunes.ingresadas());
        DiaCarga miercoles = r.dias().get(2);
        assertEquals(1, miercoles.entregadas());
        DiaCarga viernes = r.dias().get(4);
        assertEquals(0, new BigDecimal("3.5").compareTo(viernes.horasProgramadas()));
        assertEquals(2, r.totalIngresadas());
        assertEquals(1, r.totalEntregadas());
        assertEquals(0, new BigDecimal("3.5").compareTo(r.totalHorasProgramadas()));
    }

    // ---- proyectos ----

    @Test
    void losProyectosSeAgrupanPorEstadoYPorGrupo() {
        orden(1, EstadoOrden.RECIBIDO, "1");
        orden(2, EstadoOrden.EN_DIAGNOSTICO, "1");
        orden(3, EstadoOrden.EN_REPARACION, "1");
        orden(4, EstadoOrden.REPARADO, "1");
        orden(5, EstadoOrden.ENTREGADO, "1");
        orden(6, EstadoOrden.ENTREGADO, "1");
        orden(7, EstadoOrden.CANCELADO, "1");

        ProyectosResponse r = servicio.proyectos();

        assertEquals(1, r.noIniciadas());
        assertEquals(2, r.enProceso());
        assertEquals(3, r.terminadas());
        assertEquals(1, r.canceladas());
        assertEquals(7, r.total());
        assertEquals(EstadoOrden.values().length, r.porEstado().size());
        assertEquals(2L, r.porEstado().get(EstadoOrden.ENTREGADO));
        assertEquals(0L, r.porEstado().get(EstadoOrden.ESPERANDO_APROBACION));
    }

    // ---- satisfacción ----

    @Test
    void laSatisfaccionTraeLasCincoCalificacionesAunqueFalten() {
        when(resenas.promedio()).thenReturn(4.0 / 3.0 * 3.0 + 0.04);
        when(resenas.count()).thenReturn(5L);
        when(resenas.countByCalificacion((short) 5)).thenReturn(3L);
        when(resenas.countByCalificacion((short) 4)).thenReturn(1L);
        when(resenas.countByCalificacion((short) 1)).thenReturn(1L);

        SatisfaccionResponse r = servicio.satisfaccion();

        assertEquals(5, r.distribucion().size());
        assertEquals(1, r.distribucion().get(0).calificacion());
        assertEquals(1, r.distribucion().get(0).cantidad());
        assertEquals(0, r.distribucion().get(1).cantidad());
        assertEquals(3, r.distribucion().get(4).cantidad());
        assertEquals(5, r.total());
        assertEquals(new BigDecimal("4.0"), r.promedio());
    }

    @Test
    void sinResenasElPromedioEsNulo() {
        SatisfaccionResponse r = servicio.satisfaccion();

        assertNull(r.promedio());
        assertEquals(0, r.total());
        assertEquals(5, r.distribucion().size());
    }

    // ---- finanzas ----

    @Test
    void lasFinanzasSumanIngresosGastosYBalancePorDia() {
        losPagos.add(pago("2026-11-02T15:00:00Z", "100000"));
        losPagos.add(pago("2026-11-02T18:00:00Z", "50000.50"));
        losPagos.add(pago("2026-11-20T15:00:00Z", "30000"));
        // Octubre y diciembre quedan fuera del mes.
        losPagos.add(pago("2026-10-31T15:00:00Z", "999"));
        losPagos.add(pago("2026-12-01T15:00:00Z", "999"));
        lasCompras.add(compra("2026-11-02T16:00:00Z", "40000"));
        lasCompras.add(compra("2026-11-25T16:00:00Z", "10000"));
        // 1 dic 02:00 UTC = 30 nov 21:00 en Bogotá: pertenece a noviembre.
        lasCompras.add(compra("2026-12-01T02:00:00Z", "5000"));

        FinanzasResponse r = servicio.finanzas(Periodo.MES, HOY);

        assertEquals(30, r.dias().size());
        DiaFinanzas dia2 = r.dias().get(1);
        assertEquals(LocalDate.of(2026, 11, 2), dia2.fecha());
        assertEquals(0, new BigDecimal("150000.50").compareTo(dia2.ingresos()));
        assertEquals(0, new BigDecimal("40000").compareTo(dia2.gastos()));
        assertEquals(0, new BigDecimal("180000.50").compareTo(r.totalIngresos()));
        assertEquals(0, new BigDecimal("55000").compareTo(r.totalGastos()));
        assertEquals(0, new BigDecimal("125000.50").compareTo(r.balance()));
        assertEquals(0, new BigDecimal("5000").compareTo(r.dias().get(29).gastos()));
    }

    @Test
    void lasFinanzasSemanalesSoloCubrenLaSemana() {
        losPagos.add(pago("2026-11-25T15:00:00Z", "20000"));
        losPagos.add(pago("2026-11-10T15:00:00Z", "99999"));

        FinanzasResponse r = servicio.finanzas(Periodo.SEMANA, HOY);

        assertEquals(7, r.dias().size());
        assertEquals(0, new BigDecimal("20000").compareTo(r.totalIngresos()));
        assertEquals(0, BigDecimal.ZERO.compareTo(r.totalGastos()));
        assertEquals(0, new BigDecimal("20000").compareTo(r.balance()));
    }

    @Test
    void conGastosMayoresQueIngresosElBalanceEsNegativo() {
        lasCompras.add(compra("2026-11-25T15:00:00Z", "70000"));
        losPagos.add(pago("2026-11-25T15:00:00Z", "20000"));

        FinanzasResponse r = servicio.finanzas(Periodo.MES, HOY);

        assertEquals(0, new BigDecimal("-50000").compareTo(r.balance()));
    }
}
