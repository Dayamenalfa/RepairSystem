package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.repairsystem.api.domain.TipoNotificacion;
import com.repairsystem.api.domain.Cliente;
import com.repairsystem.api.domain.ConfiguracionTaller;
import com.repairsystem.api.domain.EstadoDomicilio;
import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.Prioridad;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.SolicitudDomicilio;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.TipoDomicilio;
import com.repairsystem.api.domain.Verificacion;
import com.repairsystem.api.presentation.dto.DomicilioDtos.CambiarEstadoDomicilioRequest;
import com.repairsystem.api.presentation.dto.DomicilioDtos.CrearDomicilioRequest;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.ClienteRepository;
import com.repairsystem.api.repository.ConfiguracionTallerRepository;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import com.repairsystem.api.repository.SolicitudDomicilioRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class DomicilioServiceTest {

    private final SolicitudDomicilioRepository domicilios = mock(SolicitudDomicilioRepository.class);
    private final ClienteRepository clientes = mock(ClienteRepository.class);
    private final OrdenReparacionRepository ordenes = mock(OrdenReparacionRepository.class);
    private final ConfiguracionTallerRepository configuraciones = mock(ConfiguracionTallerRepository.class);
    private final TecnicoRepository tecnicos = mock(TecnicoRepository.class);
    private final ConfiguracionService configuracion = new ConfiguracionService(configuraciones, tecnicos);
    private final RegistroNotificador notificador = new RegistroNotificador();
    private final DomicilioService servicio =
            new DomicilioService(domicilios, clientes, ordenes, configuracion, notificador);

    private final AuthenticatedUser clienteUsuario = new AuthenticatedUser(10L, "c@demo.com", Rol.CLIENTE);
    private final AuthenticatedUser tecnicoUsuario = new AuthenticatedUser(20L, "t@demo.com", Rol.TECNICO);
    private final Cliente cliente = TestDatos.cliente(5L, 10L);
    private final ConfiguracionTaller config = new ConfiguracionTaller();

    DomicilioServiceTest() {
        Tecnico t = new Tecnico();
        t.setId(1L);
        t.setVerificacion(Verificacion.APROBADO);
        t.setDireccionTaller("Carrera 9 # 12-34");
        when(tecnicos.findFirstByVerificacionOrderByIdAsc(Verificacion.APROBADO)).thenReturn(Optional.of(t));
        config.setTecnico(t);
        config.setTarifaHora(BigDecimal.ZERO);
        config.setMargenPorcentaje(BigDecimal.ZERO);
        config.setHorasPorDia(new BigDecimal("6"));
        config.setDiasLaborales("LUN,MAR,MIE,JUE,VIE");
        config.setHoraInicio(LocalTime.of(8, 0));
        config.setHoraFin(LocalTime.of(17, 0));
        config.setGarantiaDiasPorDefecto(30);
        config.setMensajeriaWhatsapp("+57 300 111 2233");
        config.setTelefonoWhatsapp("573007654321");
        when(configuraciones.findByTecnicoId(1L)).thenReturn(Optional.of(config));
        when(clientes.findByUsuarioId(10L)).thenReturn(Optional.of(cliente));
        when(domicilios.save(any(SolicitudDomicilio.class))).thenAnswer(i -> {
            SolicitudDomicilio s = i.getArgument(0);
            if (s.getId() == null) {
                s.setId(9L);
            }
            return s;
        });
    }

    private static CrearDomicilioRequest pedido(TipoDomicilio tipo, Long ordenId) {
        return new CrearDomicilioRequest(tipo, ordenId, "  Calle 15 # 10-20 ", "Centro", "Casa de rejas negras",
                "2:00 p. m. a 5:00 p. m.", null);
    }

    private OrdenReparacion ordenPropia(long id, EstadoOrden estado) {
        OrdenReparacion o = TestDatos.orden(id, cliente, estado, Prioridad.NORMAL, "2");
        when(ordenes.findById(id)).thenReturn(Optional.of(o));
        return o;
    }

    private SolicitudDomicilio solicitud(EstadoDomicilio estado, TipoDomicilio tipo, long usuarioDueno) {
        SolicitudDomicilio s = new SolicitudDomicilio();
        s.setId(1L);
        s.setCliente(usuarioDueno == 10L ? cliente : TestDatos.cliente(6L, usuarioDueno));
        s.setTipo(tipo);
        s.setEstado(estado);
        s.setDireccion("Calle 15 # 10-20");
        when(domicilios.findById(1L)).thenReturn(Optional.of(s));
        return s;
    }

    private static CambiarEstadoDomicilioRequest estado(EstadoDomicilio e, String motivo) {
        return new CambiarEstadoDomicilioRequest(e, motivo);
    }

    private static void assertEstado(HttpStatus esperado, Runnable accion) {
        ApiException e = assertThrows(ApiException.class, accion::run);
        assertEquals(esperado, e.getStatus());
    }

    // ---- crear ----

    @Test
    void unaRecogidaSinOrdenQuedaPendienteYTraeElEnlaceDeWhatsApp() {
        var r = servicio.crear(clienteUsuario, pedido(TipoDomicilio.RECOGIDA, null));

        assertEquals(9L, r.id());
        assertEquals(EstadoDomicilio.PENDIENTE, r.estado());
        assertNull(r.ordenId());
        assertEquals("Calle 15 # 10-20", r.direccion());
        assertTrue(r.whatsappUrl().startsWith("https://wa.me/573001112233?text="));
        assertTrue(r.whatsappUrl().contains("Solicito%20una%20recogida"));
        assertTrue(r.whatsappUrl().contains("Solicitud%20%239"));
        assertEquals("Carlos Demo", r.clienteNombre());
    }

    @Test
    void laRecogidaIndicaDondeRecogerYAdondeLlevarElEquipo() {
        var r = servicio.crear(clienteUsuario, pedido(TipoDomicilio.RECOGIDA, null));

        String mensaje = java.net.URLDecoder.decode(r.whatsappUrl().replace("%20", "+"), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(mensaje.contains("Recoger en: Calle 15 # 10-20"));
        assertTrue(mensaje.contains("Llevar al taller: Carrera 9 # 12-34"));
    }

    @Test
    void laEntregaIndicaDeQueTallerSaleYAdondeSeEntrega() {
        ordenPropia(8, EstadoOrden.REPARADO);

        var r = servicio.crear(clienteUsuario, pedido(TipoDomicilio.ENTREGA, 8L));

        String mensaje = java.net.URLDecoder.decode(r.whatsappUrl().replace("%20", "+"), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(mensaje.contains("Recoger en el taller: Carrera 9 # 12-34"));
        assertTrue(mensaje.contains("Entregar en: Calle 15 # 10-20"));
    }

    @Test
    void laRecogidaDeUnaOrdenRecienCreadaIncluyeElCodigoDeSeguimiento() {
        ordenPropia(7, EstadoOrden.RECIBIDO);

        var r = servicio.crear(clienteUsuario, pedido(TipoDomicilio.RECOGIDA, 7L));

        assertEquals(7L, r.ordenId());
        assertEquals("RS-7", r.codigoSeguimiento());
        assertTrue(r.whatsappUrl().contains("RS-7"));
    }

    @Test
    void laEntregaExigeLaOrdenYQueEsteReparada() {
        assertEstado(HttpStatus.BAD_REQUEST, () -> servicio.crear(clienteUsuario, pedido(TipoDomicilio.ENTREGA, null)));

        ordenPropia(7, EstadoOrden.EN_REPARACION);
        assertEstado(HttpStatus.CONFLICT, () -> servicio.crear(clienteUsuario, pedido(TipoDomicilio.ENTREGA, 7L)));

        ordenPropia(8, EstadoOrden.REPARADO);
        var r = servicio.crear(clienteUsuario, pedido(TipoDomicilio.ENTREGA, 8L));
        assertEquals(TipoDomicilio.ENTREGA, r.tipo());
    }

    @Test
    void laRecogidaSoloAplicaMientrasElTallerNoTieneElEquipo() {
        ordenPropia(7, EstadoOrden.EN_REPARACION);
        assertEstado(HttpStatus.CONFLICT, () -> servicio.crear(clienteUsuario, pedido(TipoDomicilio.RECOGIDA, 7L)));
    }

    @Test
    void noSePuedePedirDomicilioDeLaOrdenDeOtroCliente() {
        OrdenReparacion ajena = TestDatos.orden(7, TestDatos.cliente(6L, 99L), EstadoOrden.RECIBIDO, Prioridad.NORMAL, "2");
        when(ordenes.findById(7L)).thenReturn(Optional.of(ajena));
        assertEstado(HttpStatus.NOT_FOUND, () -> servicio.crear(clienteUsuario, pedido(TipoDomicilio.RECOGIDA, 7L)));
        assertEstado(HttpStatus.NOT_FOUND, () -> servicio.crear(clienteUsuario, pedido(TipoDomicilio.RECOGIDA, 404L)));
    }

    @Test
    void noSeRepiteUnaSolicitudActivaParaLaMismaOrdenYTipo() {
        ordenPropia(7, EstadoOrden.RECIBIDO);
        when(domicilios.existsByOrdenIdAndTipoAndEstadoIn(any(), any(), any())).thenReturn(true);
        assertEstado(HttpStatus.CONFLICT, () -> servicio.crear(clienteUsuario, pedido(TipoDomicilio.RECOGIDA, 7L)));
    }

    @Test
    void laFechaPreferidaNoPuedeEstarEnElPasado() {
        var ayer = new CrearDomicilioRequest(TipoDomicilio.RECOGIDA, null, "Calle 1", null, null, null,
                LocalDate.now(PlanificadorEntrega.ZONA).minusDays(1));
        assertEstado(HttpStatus.BAD_REQUEST, () -> servicio.crear(clienteUsuario, ayer));
    }

    @Test
    void siNoHayMensajeriaSeUsaElWhatsAppDelTaller() {
        config.setMensajeriaWhatsapp(null);
        var r = servicio.crear(clienteUsuario, pedido(TipoDomicilio.RECOGIDA, null));
        assertTrue(r.whatsappUrl().startsWith("https://wa.me/573007654321?text="));
    }

    @Test
    void sinNingunWhatsAppConfiguradoNoSePuedeCrear() {
        config.setMensajeriaWhatsapp("   ");
        config.setTelefonoWhatsapp(null);
        assertEstado(HttpStatus.CONFLICT, () -> servicio.crear(clienteUsuario, pedido(TipoDomicilio.RECOGIDA, null)));
    }

    // ---- el cliente cancela ----

    @Test
    void elClienteCancelaConMotivo() {
        SolicitudDomicilio s = solicitud(EstadoDomicilio.PENDIENTE, TipoDomicilio.RECOGIDA, 10L);

        var r = servicio.cambiarEstado(clienteUsuario, 1L, estado(EstadoDomicilio.CANCELADA, "  Ya lo llevé yo  "));

        assertEquals(EstadoDomicilio.CANCELADA, r.estado());
        assertEquals("Ya lo llevé yo", s.getMotivoCancelacion());
    }

    @Test
    void elClienteNoPuedeCancelarSinMotivoNiHacerOtraCosa() {
        solicitud(EstadoDomicilio.CONFIRMADA, TipoDomicilio.RECOGIDA, 10L);
        assertEstado(HttpStatus.BAD_REQUEST,
                () -> servicio.cambiarEstado(clienteUsuario, 1L, estado(EstadoDomicilio.CANCELADA, "  ")));
        assertEstado(HttpStatus.FORBIDDEN,
                () -> servicio.cambiarEstado(clienteUsuario, 1L, estado(EstadoDomicilio.RECOGIDA, null)));
    }

    @Test
    void unaSolicitudYaRecogidaNoSePuedeCancelar() {
        solicitud(EstadoDomicilio.RECOGIDA, TipoDomicilio.RECOGIDA, 10L);
        assertEstado(HttpStatus.CONFLICT,
                () -> servicio.cambiarEstado(clienteUsuario, 1L, estado(EstadoDomicilio.CANCELADA, "Cambié de idea")));
    }

    @Test
    void elClienteNoVeLasSolicitudesDeOtro() {
        solicitud(EstadoDomicilio.PENDIENTE, TipoDomicilio.RECOGIDA, 99L);
        assertEstado(HttpStatus.NOT_FOUND,
                () -> servicio.cambiarEstado(clienteUsuario, 1L, estado(EstadoDomicilio.CANCELADA, "x")));
        assertEstado(HttpStatus.NOT_FOUND,
                () -> servicio.cambiarEstado(clienteUsuario, 404L, estado(EstadoDomicilio.CANCELADA, "x")));
    }

    // ---- el técnico avanza ----

    @Test
    void laRecogidaAvanzaPendienteConfirmadaRecogida() {
        solicitud(EstadoDomicilio.PENDIENTE, TipoDomicilio.RECOGIDA, 10L);

        assertEquals(EstadoDomicilio.CONFIRMADA,
                servicio.cambiarEstado(tecnicoUsuario, 1L, estado(EstadoDomicilio.CONFIRMADA, null)).estado());
        assertEquals(EstadoDomicilio.RECOGIDA,
                servicio.cambiarEstado(tecnicoUsuario, 1L, estado(EstadoDomicilio.RECOGIDA, null)).estado());
    }

    @Test
    void laEntregaAvanzaPendienteConfirmadaEntregada() {
        solicitud(EstadoDomicilio.PENDIENTE, TipoDomicilio.ENTREGA, 10L);

        servicio.cambiarEstado(tecnicoUsuario, 1L, estado(EstadoDomicilio.CONFIRMADA, null));
        assertEquals(EstadoDomicilio.ENTREGADA,
                servicio.cambiarEstado(tecnicoUsuario, 1L, estado(EstadoDomicilio.ENTREGADA, null)).estado());
    }

    @Test
    void elTecnicoNoSaltaPasosNiMezclaTipos() {
        solicitud(EstadoDomicilio.PENDIENTE, TipoDomicilio.RECOGIDA, 10L);
        assertEstado(HttpStatus.CONFLICT,
                () -> servicio.cambiarEstado(tecnicoUsuario, 1L, estado(EstadoDomicilio.RECOGIDA, null)));
        assertEstado(HttpStatus.CONFLICT,
                () -> servicio.cambiarEstado(tecnicoUsuario, 1L, estado(EstadoDomicilio.CANCELADA, null)));

        solicitud(EstadoDomicilio.CONFIRMADA, TipoDomicilio.RECOGIDA, 10L);
        assertEstado(HttpStatus.CONFLICT,
                () -> servicio.cambiarEstado(tecnicoUsuario, 1L, estado(EstadoDomicilio.ENTREGADA, null)));
        assertEstado(HttpStatus.CONFLICT,
                () -> servicio.cambiarEstado(tecnicoUsuario, 1L, estado(EstadoDomicilio.CONFIRMADA, null)));
    }

    // ---- avisos automáticos ----

    @Test
    void unaSolicitudNuevaAvisaAlTecnico() {
        servicio.crear(clienteUsuario, pedido(TipoDomicilio.RECOGIDA, null));

        var aviso = notificador.de(TipoNotificacion.DOMICILIO_NUEVO).get(0);
        assertEquals(RegistroNotificador.Destino.TECNICOS, aviso.destino());
        assertEquals("/taller/domicilios", aviso.enlace());
        assertTrue(aviso.mensaje().contains("Carlos Demo"));
    }

    @Test
    void cuandoElTecnicoAvanzaLaSolicitudSeAvisaAlCliente() {
        solicitud(EstadoDomicilio.PENDIENTE, TipoDomicilio.RECOGIDA, 10L);

        servicio.cambiarEstado(tecnicoUsuario, 1L, estado(EstadoDomicilio.CONFIRMADA, null));

        var aviso = notificador.de(TipoNotificacion.DOMICILIO_ESTADO).get(0);
        assertEquals(RegistroNotificador.Destino.USUARIO, aviso.destino());
        assertEquals(10L, aviso.usuarioId());
        assertEquals("/cliente/domicilio", aviso.enlace());
    }

    @Test
    void cuandoElClienteCancelaSeAvisaAlTecnicoConElMotivo() {
        solicitud(EstadoDomicilio.PENDIENTE, TipoDomicilio.RECOGIDA, 10L);

        servicio.cambiarEstado(clienteUsuario, 1L, estado(EstadoDomicilio.CANCELADA, "Ya lo llevé yo"));

        var aviso = notificador.de(TipoNotificacion.DOMICILIO_ESTADO).get(0);
        assertEquals(RegistroNotificador.Destino.TECNICOS, aviso.destino());
        assertTrue(aviso.mensaje().contains("Ya lo llevé yo"));
    }

    @Test
    void siElCambioNoEsValidoNoSeAvisaNada() {
        solicitud(EstadoDomicilio.PENDIENTE, TipoDomicilio.RECOGIDA, 10L);
        assertEstado(HttpStatus.CONFLICT,
                () -> servicio.cambiarEstado(tecnicoUsuario, 1L, estado(EstadoDomicilio.RECOGIDA, null)));
        assertTrue(notificador.avisos.isEmpty());
    }
}
