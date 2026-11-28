package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.repairsystem.api.domain.TipoNotificacion;
import com.repairsystem.api.domain.Cliente;
import com.repairsystem.api.domain.ConfiguracionTaller;
import com.repairsystem.api.domain.Cotizacion;
import com.repairsystem.api.domain.Dispositivo;
import com.repairsystem.api.domain.EstadoCotizacion;
import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.Material;
import com.repairsystem.api.domain.MaterialRequerido;
import com.repairsystem.api.domain.OrdenEstadoHistorial;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.ServicioCatalogo;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.TipoDispositivo;
import com.repairsystem.api.domain.Usuario;
import com.repairsystem.api.domain.Verificacion;
import com.repairsystem.api.presentation.dto.CotizacionDtos.AccionCotizacion;
import com.repairsystem.api.presentation.dto.CotizacionDtos.AjustarCotizacionRequest;
import com.repairsystem.api.presentation.dto.CotizacionDtos.CrearCotizacionRequest;
import com.repairsystem.api.presentation.dto.CotizacionDtos.RespuestaCotizacionRequest;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.ClienteRepository;
import com.repairsystem.api.repository.ConfiguracionTallerRepository;
import com.repairsystem.api.repository.CotizacionRepository;
import com.repairsystem.api.repository.DispositivoRepository;
import com.repairsystem.api.repository.MaterialRepository;
import com.repairsystem.api.repository.OrdenEstadoHistorialRepository;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import com.repairsystem.api.repository.ServicioCatalogoRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.repository.UsuarioRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

class CotizacionServiceTest {

    private final CotizacionRepository cotizaciones = mock(CotizacionRepository.class);
    private final ClienteRepository clientes = mock(ClienteRepository.class);
    private final DispositivoRepository dispositivos = mock(DispositivoRepository.class);
    private final ServicioCatalogoRepository servicios = mock(ServicioCatalogoRepository.class);
    private final MaterialRepository materiales = mock(MaterialRepository.class);
    private final OrdenReparacionRepository ordenes = mock(OrdenReparacionRepository.class);
    private final OrdenEstadoHistorialRepository historial = mock(OrdenEstadoHistorialRepository.class);
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final ConfiguracionTallerRepository configuraciones = mock(ConfiguracionTallerRepository.class);
    private final TecnicoRepository tecnicos = mock(TecnicoRepository.class);
    private final ConfiguracionService configuracion = new ConfiguracionService(configuraciones, tecnicos);
    private final AgendaService agenda = new AgendaService(ordenes, configuracion);
    private final RegistroNotificador notificador = new RegistroNotificador();
    private final CotizacionService servicio = new CotizacionService(
            cotizaciones, clientes, dispositivos, servicios, materiales, ordenes, historial, usuarios,
            new CodigoSeguimientoGenerator(), configuracion, agenda, notificador);

    private final AuthenticatedUser clienteUsuario = new AuthenticatedUser(10L, "c@demo.com", Rol.CLIENTE);
    private final Cliente cliente = cliente(5L, 10L);
    private ConfiguracionTaller config;

    CotizacionServiceTest() {
        Tecnico t = new Tecnico();
        t.setId(1L);
        t.setVerificacion(Verificacion.APROBADO);
        when(tecnicos.findFirstByVerificacionOrderByIdAsc(Verificacion.APROBADO)).thenReturn(Optional.of(t));
        config = new ConfiguracionTaller();
        config.setTecnico(t);
        config.setTarifaHora(new BigDecimal("30000"));
        config.setMargenPorcentaje(new BigDecimal("20"));
        config.setHorasPorDia(new BigDecimal("6"));
        config.setDiasLaborales("LUN,MAR,MIE,JUE,VIE,SAB,DOM");
        config.setHoraInicio(LocalTime.of(8, 0));
        config.setHoraFin(LocalTime.of(17, 0));
        config.setGarantiaDiasPorDefecto(45);
        when(configuraciones.findByTecnicoId(1L)).thenReturn(Optional.of(config));
        when(clientes.findByUsuarioId(10L)).thenReturn(Optional.of(cliente));
        when(cotizaciones.save(any(Cotizacion.class))).thenAnswer(i -> i.getArgument(0));
    }

    private static Cliente cliente(long id, long usuarioId) {
        Usuario u = new Usuario();
        u.setId(usuarioId);
        u.setNombres("Carlos");
        u.setApellidos("Demo");
        Cliente c = new Cliente();
        c.setId(id);
        c.setUsuario(u);
        return c;
    }

    private static CrearCotizacionRequest pedido(String problema) {
        return new CrearCotizacionRequest(null, TipoDispositivo.CELULAR, "Samsung", "Galaxy A54", problema, "  No responde  ");
    }

    /** Catálogo con "Cambio de pantalla" para Samsung: 2 h y una pantalla de 180.000. */
    private void catalogoConPantalla() {
        ServicioCatalogo s = new ServicioCatalogo();
        s.setId(1L);
        s.setTipoDispositivo(TipoDispositivo.CELULAR);
        s.setMarca("Samsung");
        s.setProblema("Cambio de pantalla");
        s.setHorasEstimadas(new BigDecimal("2"));
        s.setActivo(true);
        s.getMateriales().add(new MaterialRequerido(7L, BigDecimal.ONE));
        when(servicios.findByActivoTrueOrderByMarcaAscModeloAscProblemaAsc()).thenReturn(List.of(s));
        Material pantalla = new Material();
        pantalla.setId(7L);
        pantalla.setCostoUnitario(new BigDecimal("180000"));
        when(materiales.findAllById(any())).thenReturn(List.of(pantalla));
    }

    private Cotizacion cotizacion(long id, EstadoCotizacion estado, long usuarioDueno) {
        Cotizacion c = new Cotizacion();
        c.setId(id);
        c.setCliente(usuarioDueno == 10L ? cliente : cliente(6L, usuarioDueno));
        c.setTipoDispositivo(TipoDispositivo.CELULAR);
        c.setMarca("Samsung");
        c.setModelo("Galaxy A54");
        c.setProblema("Cambio de pantalla");
        c.setDescripcion("No responde");
        c.setHorasEstimadas(new BigDecimal("2"));
        c.setCostoMateriales(new BigDecimal("180000"));
        c.setCostoManoObra(new BigDecimal("60000"));
        c.setMargenPorcentaje(new BigDecimal("20"));
        c.setTotal(new BigDecimal("288000"));
        c.setEstado(estado);
        c.setFechaEntregaEstimada(Instant.now().plus(3, ChronoUnit.DAYS));
        c.setVigenteHasta(Instant.now().plus(5, ChronoUnit.DAYS));
        when(cotizaciones.findById(id)).thenReturn(Optional.of(c));
        return c;
    }

    // ---- solicitud ----

    @Test
    void unaSolicitudCubiertaPorElCatalogoSeCotizaSola() {
        catalogoConPantalla();

        var r = servicio.crear(clienteUsuario, pedido("cambio de pantalla"));

        assertEquals(EstadoCotizacion.COTIZADA, r.estado());
        assertEquals(0, new BigDecimal("180000").compareTo(r.costoMateriales()));
        assertEquals(0, new BigDecimal("60000").compareTo(r.costoManoObra()));
        assertEquals(0, new BigDecimal("20").compareTo(r.margenPorcentaje()));
        assertEquals(0, new BigDecimal("288000").compareTo(r.total()));
        assertEquals("No responde", r.descripcion());
        assertEquals("Carlos Demo", r.clienteNombre());
        assertNotNull(r.fechaEntregaEstimada());
        assertTrue(r.fechaEntregaEstimada().isAfter(Instant.now()));
        assertTrue(r.vigenteHasta().isAfter(Instant.now().plus(6, ChronoUnit.DAYS)));
        assertNull(r.ordenId());
    }

    @Test
    void laFechaDeEntregaSumaLasHorasQueYaHayEnCola() {
        catalogoConPantalla();
        // Con 20 h en cola y 6 h por día, el trabajo de 2 h termina bastante después que sin cola.
        var sinCola = servicio.crear(clienteUsuario, pedido("Cambio de pantalla")).fechaEntregaEstimada();
        when(ordenes.sumarHorasEstimadas(any())).thenReturn(new BigDecimal("20"));

        var conCola = servicio.crear(clienteUsuario, pedido("Cambio de pantalla")).fechaEntregaEstimada();

        assertTrue(conCola.isAfter(sinCola.plus(2, ChronoUnit.DAYS)));
    }

    @Test
    void sinServicioEnElCatalogoQuedaPendienteDeRevision() {
        catalogoConPantalla();

        var r = servicio.crear(clienteUsuario, pedido("Se mojó"));

        assertEquals(EstadoCotizacion.PENDIENTE_REVISION, r.estado());
        assertEquals(0, BigDecimal.ZERO.compareTo(r.total()));
        assertNull(r.fechaEntregaEstimada());
        assertNull(r.vigenteHasta());
    }

    @Test
    void sinTarifaConfiguradaQuedaPendienteDeRevision() {
        catalogoConPantalla();
        config.setTarifaHora(BigDecimal.ZERO);

        var r = servicio.crear(clienteUsuario, pedido("Cambio de pantalla"));

        assertEquals(EstadoCotizacion.PENDIENTE_REVISION, r.estado());
        assertEquals(0, BigDecimal.ZERO.compareTo(r.total()));
    }

    @Test
    void conDispositivoTomaTipoMarcaYModeloDeEse() {
        catalogoConPantalla();
        Dispositivo d = new Dispositivo();
        d.setId(3L);
        d.setCliente(cliente);
        d.setActivo(true);
        d.setTipo(TipoDispositivo.CELULAR);
        d.setMarca("Samsung");
        d.setModelo("Galaxy S21");
        when(dispositivos.findById(3L)).thenReturn(Optional.of(d));

        var r = servicio.crear(clienteUsuario,
                new CrearCotizacionRequest(3L, null, null, null, "Cambio de pantalla", null));

        assertEquals("Galaxy S21", r.modelo());
        assertEquals(3L, r.dispositivoId());
        assertEquals(EstadoCotizacion.COTIZADA, r.estado());
    }

    @Test
    void noSePuedeCotizarElDispositivoDeOtroCliente() {
        Dispositivo ajeno = new Dispositivo();
        ajeno.setId(3L);
        ajeno.setCliente(cliente(6L, 11L));
        ajeno.setActivo(true);
        when(dispositivos.findById(3L)).thenReturn(Optional.of(ajeno));

        var ex = assertThrows(ApiException.class, () -> servicio.crear(clienteUsuario,
                new CrearCotizacionRequest(3L, null, null, null, "Cambio de pantalla", null)));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void sinDispositivoElTipoLaMarcaYElModeloSonObligatorios() {
        var ex = assertThrows(ApiException.class, () -> servicio.crear(clienteUsuario,
                new CrearCotizacionRequest(null, TipoDispositivo.CELULAR, "Samsung", " ", "Cambio de pantalla", null)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    // ---- ajuste del técnico ----

    @Test
    void elTecnicoCotizaManualmenteUnaSolicitudPendiente() {
        Cotizacion c = cotizacion(1L, EstadoCotizacion.PENDIENTE_REVISION, 10L);
        c.setHorasEstimadas(BigDecimal.ZERO);
        c.setCostoMateriales(BigDecimal.ZERO);
        c.setCostoManoObra(BigDecimal.ZERO);
        c.setTotal(BigDecimal.ZERO);
        c.setFechaEntregaEstimada(null);
        c.setVigenteHasta(null);

        var r = servicio.ajustar(1L, new AjustarCotizacionRequest(new BigDecimal("3"), new BigDecimal("50000"), null, null));

        // (50.000 + 3 h × 30.000) × 1,20 = 168.000
        assertEquals(EstadoCotizacion.COTIZADA, r.estado());
        assertEquals(0, new BigDecimal("168000").compareTo(r.total()));
        assertEquals(0, new BigDecimal("90000").compareTo(r.costoManoObra()));
        assertNotNull(r.fechaEntregaEstimada());
        assertNotNull(r.vigenteHasta());
    }

    @Test
    void elTecnicoPuedeFijarLaManoDeObraYElMargen() {
        cotizacion(1L, EstadoCotizacion.COTIZADA, 10L);

        var r = servicio.ajustar(1L, new AjustarCotizacionRequest(null, null, new BigDecimal("100000"), BigDecimal.ZERO));

        assertEquals(0, new BigDecimal("280000").compareTo(r.total()));
        assertEquals(0, BigDecimal.ZERO.compareTo(r.margenPorcentaje()));
    }

    @Test
    void ajustarSinHorasEstimadasDa400() {
        Cotizacion c = cotizacion(1L, EstadoCotizacion.PENDIENTE_REVISION, 10L);
        c.setHorasEstimadas(BigDecimal.ZERO);

        var ex = assertThrows(ApiException.class,
                () -> servicio.ajustar(1L, new AjustarCotizacionRequest(null, new BigDecimal("1000"), null, null)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void noSeAjustaUnaCotizacionYaRespondida() {
        cotizacion(1L, EstadoCotizacion.APROBADA, 10L);
        cotizacion(2L, EstadoCotizacion.RECHAZADA, 10L);

        var aprobada = assertThrows(ApiException.class,
                () -> servicio.ajustar(1L, new AjustarCotizacionRequest(BigDecimal.ONE, null, null, null)));
        var rechazada = assertThrows(ApiException.class,
                () -> servicio.ajustar(2L, new AjustarCotizacionRequest(BigDecimal.ONE, null, null, null)));

        assertEquals(HttpStatus.CONFLICT, aprobada.getStatus());
        assertEquals(HttpStatus.CONFLICT, rechazada.getStatus());
    }

    // ---- respuesta del cliente ----

    private OrdenReparacion[] capturarOrden() {
        OrdenReparacion[] guardada = new OrdenReparacion[1];
        when(ordenes.save(any(OrdenReparacion.class))).thenAnswer(i -> {
            OrdenReparacion o = i.getArgument(0);
            o.setId(99L);
            guardada[0] = o;
            return o;
        });
        when(dispositivos.save(any(Dispositivo.class))).thenAnswer(i -> {
            Dispositivo d = i.getArgument(0);
            d.setId(77L);
            return d;
        });
        return guardada;
    }

    @Test
    void aprobarUnaCotizacionCreaLaOrdenConElPrecioAprobado() {
        Cotizacion c = cotizacion(1L, EstadoCotizacion.COTIZADA, 10L);
        OrdenReparacion[] guardada = capturarOrden();
        OrdenEstadoHistorial[] hist = new OrdenEstadoHistorial[1];
        when(historial.save(any(OrdenEstadoHistorial.class))).thenAnswer(i -> {
            hist[0] = i.getArgument(0);
            return hist[0];
        });

        var r = servicio.responder(clienteUsuario, 1L, new RespuestaCotizacionRequest(AccionCotizacion.APROBAR));

        assertEquals(EstadoCotizacion.APROBADA, r.estado());
        assertEquals(99L, r.ordenId());
        assertEquals(EstadoCotizacion.APROBADA, c.getEstado());

        OrdenReparacion o = guardada[0];
        assertEquals(r.codigoSeguimiento(), o.getCodigoSeguimiento());
        assertEquals(EstadoOrden.RECIBIDO, o.getEstado());
        assertEquals(1L, o.getCotizacionId());
        assertEquals(45, o.getGarantiaDias());
        assertEquals("Cambio de pantalla. No responde", o.getFallaReportada());
        assertEquals(c.getFechaEntregaEstimada(), o.getFechaEntregaEstimada());
        // mano de obra + margen = 288.000 - 180.000 de materiales cotizados
        assertEquals(0, new BigDecimal("108000").compareTo(o.getCostoManoObra()));
        assertEquals(0, new BigDecimal("2").compareTo(o.getHorasEstimadas()));
        assertEquals(EstadoOrden.RECIBIDO, hist[0].getEstado());
        assertTrue(hist[0].getNota().contains("#1"));
    }

    @Test
    void siLaCotizacionNoTeniaDispositivoSeCreaUnoParaElCliente() {
        Cotizacion c = cotizacion(1L, EstadoCotizacion.COTIZADA, 10L);
        OrdenReparacion[] guardada = capturarOrden();

        servicio.responder(clienteUsuario, 1L, new RespuestaCotizacionRequest(AccionCotizacion.APROBAR));

        assertNotNull(c.getDispositivo());
        assertEquals(77L, c.getDispositivo().getId());
        assertEquals("Galaxy A54", c.getDispositivo().getModelo());
        assertTrue(c.getDispositivo().isActivo());
        assertEquals(5L, c.getDispositivo().getCliente().getId());
        assertEquals(77L, guardada[0].getDispositivo().getId());
    }

    @Test
    void noSeApruebaUnaCotizacionVencidaNiPendienteNiYaAprobada() {
        cotizacion(1L, EstadoCotizacion.VENCIDA, 10L);
        cotizacion(2L, EstadoCotizacion.PENDIENTE_REVISION, 10L);
        cotizacion(3L, EstadoCotizacion.APROBADA, 10L);
        var aprobar = new RespuestaCotizacionRequest(AccionCotizacion.APROBAR);

        for (long id : new long[] {1L, 2L, 3L}) {
            var ex = assertThrows(ApiException.class, () -> servicio.responder(clienteUsuario, id, aprobar));
            assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        }
    }

    @Test
    void rechazarMarcaLaCotizacionComoRechazada() {
        Cotizacion c = cotizacion(1L, EstadoCotizacion.COTIZADA, 10L);

        var r = servicio.responder(clienteUsuario, 1L, new RespuestaCotizacionRequest(AccionCotizacion.RECHAZAR));

        assertEquals(EstadoCotizacion.RECHAZADA, r.estado());
        assertEquals(EstadoCotizacion.RECHAZADA, c.getEstado());
    }

    @Test
    void noSeRechazaUnaCotizacionYaAprobada() {
        cotizacion(1L, EstadoCotizacion.APROBADA, 10L);

        var ex = assertThrows(ApiException.class,
                () -> servicio.responder(clienteUsuario, 1L, new RespuestaCotizacionRequest(AccionCotizacion.RECHAZAR)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    // ---- visibilidad ----

    @Test
    void elClienteNoVeNiRespondeCotizacionesAjenas() {
        cotizacion(1L, EstadoCotizacion.COTIZADA, 11L);

        var ver = assertThrows(ApiException.class, () -> servicio.obtener(clienteUsuario, 1L));
        var responder = assertThrows(ApiException.class,
                () -> servicio.responder(clienteUsuario, 1L, new RespuestaCotizacionRequest(AccionCotizacion.APROBAR)));

        assertEquals(HttpStatus.NOT_FOUND, ver.getStatus());
        assertEquals(HttpStatus.NOT_FOUND, responder.getStatus());
    }

    @Test
    void elTecnicoVeCualquierCotizacion() {
        cotizacion(1L, EstadoCotizacion.COTIZADA, 11L);
        var tecnico = new AuthenticatedUser(20L, "t@demo.com", Rol.TECNICO);

        var r = servicio.obtener(tecnico, 1L);

        assertEquals(1L, r.id());
        assertFalse(r.clienteNombre().isBlank());
    }

    @Test
    void elClienteListaSoloLasSuyas() {
        Cotizacion c = cotizacion(1L, EstadoCotizacion.COTIZADA, 10L);
        var paginacion = PageRequest.of(0, 20);
        when(cotizaciones.findByClienteIdOrderByFechaCreacionDescIdDesc(5L, paginacion))
                .thenReturn(new PageImpl<>(List.of(c), paginacion, 1));

        var pagina = servicio.listar(clienteUsuario, null, 0, 20);

        assertEquals(1, pagina.content().size());
        assertEquals(1L, pagina.totalElements());
    }

    // ---- avisos automáticos ----

    @Test
    void unaCotizacionSinPrecioAvisaAlTecnicoQueDebeRevisarla() {
        catalogoConPantalla();

        servicio.crear(clienteUsuario, pedido("Se mojó"));

        var aviso = notificador.de(TipoNotificacion.COTIZACION_REVISION).get(0);
        assertEquals(RegistroNotificador.Destino.TECNICOS, aviso.destino());
        assertTrue(aviso.mensaje().contains("Se mojó"));
    }

    @Test
    void unaCotizacionYaPreciadaNoAvisaDeRevision() {
        catalogoConPantalla();

        servicio.crear(clienteUsuario, pedido("cambio de pantalla"));

        assertTrue(notificador.avisos.isEmpty());
    }

    @Test
    void alAprobarseUnaCotizacionSeAvisaAlTecnicoConElCodigoDeLaOrden() {
        cotizacion(1L, EstadoCotizacion.COTIZADA, 10L);
        capturarOrden();
        when(historial.save(any(OrdenEstadoHistorial.class))).thenAnswer(i -> i.getArgument(0));

        var r = servicio.responder(clienteUsuario, 1L, new RespuestaCotizacionRequest(AccionCotizacion.APROBAR));

        var aviso = notificador.de(TipoNotificacion.COTIZACION_APROBADA).get(0);
        assertEquals(RegistroNotificador.Destino.TECNICOS, aviso.destino());
        assertTrue(aviso.mensaje().contains(r.codigoSeguimiento()));
        assertEquals("/taller/reparaciones/99", aviso.enlace());
    }

    @Test
    void alRechazarUnaCotizacionNoSeAvisaNada() {
        cotizacion(1L, EstadoCotizacion.COTIZADA, 10L);
        servicio.responder(clienteUsuario, 1L, new RespuestaCotizacionRequest(AccionCotizacion.RECHAZAR));
        assertTrue(notificador.avisos.isEmpty());
    }
}
