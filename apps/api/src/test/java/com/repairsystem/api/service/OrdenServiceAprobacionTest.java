package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.repairsystem.api.domain.Cliente;
import com.repairsystem.api.domain.ConfiguracionTaller;
import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.OrdenEstadoHistorial;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.Prioridad;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.Verificacion;
import com.repairsystem.api.presentation.dto.OrdenDtos.AccionAprobacion;
import com.repairsystem.api.presentation.dto.OrdenDtos.AjustarCostosRequest;
import com.repairsystem.api.presentation.dto.OrdenDtos.RespuestaOrdenRequest;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.ClienteRepository;
import com.repairsystem.api.repository.ConfiguracionTallerRepository;
import com.repairsystem.api.repository.DispositivoRepository;
import com.repairsystem.api.repository.MaterialOrdenRepository;
import com.repairsystem.api.repository.OrdenBusquedaRepository;
import com.repairsystem.api.repository.OrdenEstadoHistorialRepository;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import com.repairsystem.api.repository.PagoRepository;
import com.repairsystem.api.repository.ResenaRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.repository.UsuarioRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/** Aprobación del cliente en ESPERANDO_APROBACION y ajuste de costos del técnico. */
class OrdenServiceAprobacionTest {

    private final OrdenReparacionRepository ordenes = mock(OrdenReparacionRepository.class);
    private final OrdenEstadoHistorialRepository historial = mock(OrdenEstadoHistorialRepository.class);
    private final ConfiguracionTallerRepository configuraciones = mock(ConfiguracionTallerRepository.class);
    private final TecnicoRepository tecnicos = mock(TecnicoRepository.class);
    private final ConfiguracionService configuracion = new ConfiguracionService(configuraciones, tecnicos);
    private final AgendaService agenda = new AgendaService(ordenes, configuracion);
    private final OrdenService servicio = new OrdenService(
            ordenes, mock(OrdenBusquedaRepository.class), historial, mock(DispositivoRepository.class),
            mock(ClienteRepository.class), tecnicos, mock(UsuarioRepository.class),
            new CodigoSeguimientoGenerator(), mock(MaterialOrdenRepository.class), mock(PagoRepository.class),
            mock(ResenaRepository.class), agenda);

    private final AuthenticatedUser clienteUsuario = new AuthenticatedUser(10L, "c@demo.com", Rol.CLIENTE);
    private final Cliente cliente = TestDatos.cliente(5L, 10L);
    private final List<OrdenEstadoHistorial> guardados = new ArrayList<>();

    OrdenServiceAprobacionTest() {
        Tecnico t = new Tecnico();
        t.setId(1L);
        t.setVerificacion(Verificacion.APROBADO);
        when(tecnicos.findFirstByVerificacionOrderByIdAsc(Verificacion.APROBADO)).thenReturn(Optional.of(t));
        ConfiguracionTaller config = new ConfiguracionTaller();
        config.setTecnico(t);
        config.setTarifaHora(BigDecimal.ZERO);
        config.setMargenPorcentaje(BigDecimal.ZERO);
        config.setHorasPorDia(new BigDecimal("6"));
        config.setDiasLaborales("LUN,MAR,MIE,JUE,VIE");
        config.setHoraInicio(LocalTime.of(8, 0));
        config.setHoraFin(LocalTime.of(17, 0));
        config.setGarantiaDiasPorDefecto(30);
        when(configuraciones.findByTecnicoId(1L)).thenReturn(Optional.of(config));
        when(historial.save(any(OrdenEstadoHistorial.class))).thenAnswer(i -> {
            OrdenEstadoHistorial h = i.getArgument(0);
            guardados.add(h);
            return h;
        });
    }

    private OrdenReparacion orden(EstadoOrden estado) {
        OrdenReparacion o = TestDatos.orden(7, cliente, estado, Prioridad.NORMAL, "2");
        when(ordenes.findById(7L)).thenReturn(Optional.of(o));
        return o;
    }

    private static HttpStatus estadoDe(Runnable accion) {
        return assertThrows(ApiException.class, accion::run).getStatus();
    }

    @Test
    void alAprobarLaOrdenSigueEnReparacionYQuedaEnLaLineaDeTiempo() {
        orden(EstadoOrden.ESPERANDO_APROBACION);

        var r = servicio.responderAprobacion(clienteUsuario, 7L, new RespuestaOrdenRequest(AccionAprobacion.APROBAR, null));

        assertEquals(EstadoOrden.EN_REPARACION, r.estado());
        assertEquals(1, guardados.size());
        assertEquals(EstadoOrden.EN_REPARACION, guardados.get(0).getEstado());
        assertTrue(guardados.get(0).getNota().contains("aprobó"));
    }

    @Test
    void alRechazarLaOrdenSeCancelaConElMotivo() {
        orden(EstadoOrden.ESPERANDO_APROBACION);

        var r = servicio.responderAprobacion(clienteUsuario, 7L,
                new RespuestaOrdenRequest(AccionAprobacion.RECHAZAR, "  Es muy caro  "));

        assertEquals(EstadoOrden.CANCELADO, r.estado());
        assertTrue(guardados.get(0).getNota().endsWith("Motivo: Es muy caro"));
    }

    @Test
    void soloSeRespondeSiLaOrdenEstaEsperandoAprobacion() {
        orden(EstadoOrden.EN_REPARACION);
        assertEquals(HttpStatus.CONFLICT, estadoDe(() ->
                servicio.responderAprobacion(clienteUsuario, 7L, new RespuestaOrdenRequest(AccionAprobacion.APROBAR, null))));
    }

    @Test
    void unClienteNoRespondeLaOrdenDeOtro() {
        OrdenReparacion ajena = TestDatos.orden(7, TestDatos.cliente(6L, 99L), EstadoOrden.ESPERANDO_APROBACION,
                Prioridad.NORMAL, "2");
        when(ordenes.findById(7L)).thenReturn(Optional.of(ajena));
        assertEquals(HttpStatus.NOT_FOUND, estadoDe(() ->
                servicio.responderAprobacion(clienteUsuario, 7L, new RespuestaOrdenRequest(AccionAprobacion.APROBAR, null))));
    }

    @Test
    void elTecnicoAjustaHorasYManoDeObraYSeRedondean() {
        OrdenReparacion o = orden(EstadoOrden.EN_DIAGNOSTICO);

        var r = servicio.ajustarCostos(7L, new AjustarCostosRequest(new BigDecimal("2.55"), new BigDecimal("70000.456")));

        assertEquals(new BigDecimal("2.6"), o.getHorasEstimadas());
        assertEquals(new BigDecimal("70000.46"), o.getCostoManoObra());
        assertEquals(new BigDecimal("70000.46"), r.total());
    }

    @Test
    void sePuedeAjustarSoloUnoDeLosDosCampos() {
        OrdenReparacion o = orden(EstadoOrden.EN_DIAGNOSTICO);
        o.setCostoManoObra(new BigDecimal("50000"));

        servicio.ajustarCostos(7L, new AjustarCostosRequest(new BigDecimal("4"), null));

        assertEquals(new BigDecimal("4.0"), o.getHorasEstimadas());
        assertEquals(new BigDecimal("50000"), o.getCostoManoObra());
    }

    @Test
    void elAjusteExigeAlgunDato() {
        orden(EstadoOrden.EN_DIAGNOSTICO);
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.ajustarCostos(7L, new AjustarCostosRequest(null, null))));
    }

    @Test
    void noSeAjustanCostosDeUnaOrdenEntregadaOCancelada() {
        orden(EstadoOrden.ENTREGADO);
        assertEquals(HttpStatus.CONFLICT, estadoDe(() ->
                servicio.ajustarCostos(7L, new AjustarCostosRequest(BigDecimal.ONE, null))));
        orden(EstadoOrden.CANCELADO);
        assertEquals(HttpStatus.CONFLICT, estadoDe(() ->
                servicio.ajustarCostos(7L, new AjustarCostosRequest(BigDecimal.ONE, null))));
    }
}
