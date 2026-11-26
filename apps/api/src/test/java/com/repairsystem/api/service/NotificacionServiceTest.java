package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.repairsystem.api.domain.CanalNotificacion;
import com.repairsystem.api.domain.EstadoUsuario;
import com.repairsystem.api.domain.Notificacion;
import com.repairsystem.api.domain.PreferenciaNotificacion;
import com.repairsystem.api.domain.PreferenciaNotificacionId;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.TipoNotificacion;
import com.repairsystem.api.domain.Usuario;
import com.repairsystem.api.domain.Verificacion;
import com.repairsystem.api.presentation.dto.NotificacionDtos.PreferenciaRequest;
import com.repairsystem.api.presentation.dto.NotificacionDtos.PreferenciaResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.ClienteRepository;
import com.repairsystem.api.repository.NotificacionRepository;
import com.repairsystem.api.repository.PreferenciaNotificacionRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.repository.UsuarioRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

/** Avisos dentro de la app: se generan, se listan, se marcan como leídos y respetan las preferencias. */
class NotificacionServiceTest {

    private final NotificacionRepository notificaciones = mock(NotificacionRepository.class);
    private final PreferenciaNotificacionRepository preferencias = mock(PreferenciaNotificacionRepository.class);
    private final TecnicoRepository tecnicos = mock(TecnicoRepository.class);
    private final ClienteRepository clientes = mock(ClienteRepository.class);
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final NotificacionService servicio =
            new NotificacionService(notificaciones, preferencias, tecnicos, clientes, usuarios);

    private final AuthenticatedUser cliente = new AuthenticatedUser(10L, "c@demo.com", Rol.CLIENTE);
    private final List<Notificacion> guardadas = new ArrayList<>();
    private final List<PreferenciaNotificacion> preferenciasGuardadas = new ArrayList<>();

    NotificacionServiceTest() {
        when(usuarios.getReferenceById(any())).thenAnswer(i -> {
            Usuario u = new Usuario();
            u.setId(i.getArgument(0));
            return u;
        });
        when(notificaciones.save(any(Notificacion.class))).thenAnswer(i -> {
            Notificacion n = i.getArgument(0);
            guardadas.add(n);
            return n;
        });
        when(notificaciones.saveAll(any())).thenAnswer(i -> {
            Iterable<Notificacion> todas = i.getArgument(0);
            todas.forEach(guardadas::add);
            return todas;
        });
        when(preferencias.save(any(PreferenciaNotificacion.class))).thenAnswer(i -> {
            PreferenciaNotificacion p = i.getArgument(0);
            preferenciasGuardadas.add(p);
            return p;
        });
    }

    private static Tecnico tecnico(long id, long usuarioId) {
        Usuario u = new Usuario();
        u.setId(usuarioId);
        Tecnico t = new Tecnico();
        t.setId(id);
        t.setUsuario(u);
        t.setVerificacion(Verificacion.APROBADO);
        return t;
    }

    private static HttpStatus estadoDe(Runnable accion) {
        return assertThrows(ApiException.class, accion::run).getStatus();
    }

    // ---- generar avisos ----

    @Test
    void avisaAUnaPersonaConTodosSusDatos() {
        servicio.aUsuario(10L, TipoNotificacion.ORDEN_ESTADO, "Título", "Mensaje", "/cliente/reparaciones/7");

        assertEquals(1, guardadas.size());
        Notificacion n = guardadas.get(0);
        assertEquals(10L, n.getUsuario().getId());
        assertEquals(TipoNotificacion.ORDEN_ESTADO, n.getTipo());
        assertEquals("Título", n.getTitulo());
        assertEquals("Mensaje", n.getMensaje());
        assertEquals("/cliente/reparaciones/7", n.getEnlaceInterno());
        assertFalse(n.isLeida());
    }

    @Test
    void noAvisaSiLaPersonaApagoElCanalApp() {
        when(preferencias.findById(new PreferenciaNotificacionId(10L, CanalNotificacion.APP)))
                .thenReturn(Optional.of(new PreferenciaNotificacion(10L, CanalNotificacion.APP, false, null)));

        servicio.aUsuario(10L, TipoNotificacion.ORDEN_ESTADO, "Título", "Mensaje", null);

        assertTrue(guardadas.isEmpty());
    }

    @Test
    void sinDestinatarioNoHaceNada() {
        servicio.aUsuario(null, TipoNotificacion.ORDEN_ESTADO, "Título", "Mensaje", null);
        assertTrue(guardadas.isEmpty());
    }

    @Test
    void avisaATodosLosTecnicosAprobadosMenosAQuienesApagaronLaApp() {
        when(tecnicos.findAllByVerificacion(Verificacion.APROBADO)).thenReturn(List.of(tecnico(1, 20), tecnico(2, 21)));
        when(preferencias.usuariosConCanalInactivo(CanalNotificacion.APP)).thenReturn(List.of(21L));

        servicio.aTecnicos(TipoNotificacion.DOMICILIO_NUEVO, "Nueva solicitud", "Mensaje", "/taller/domicilios");

        assertEquals(1, guardadas.size());
        assertEquals(20L, guardadas.get(0).getUsuario().getId());
    }

    @Test
    void avisaATodosLosClientesActivosSinRepetirNiAvisarALosQueApagaronLaApp() {
        when(clientes.idsDeUsuario(EstadoUsuario.ACTIVO)).thenReturn(List.of(10L, 11L, 12L, 10L));
        when(preferencias.usuariosConCanalInactivo(CanalNotificacion.APP)).thenReturn(List.of(11L));

        servicio.aClientes(TipoNotificacion.NOTICIA, "Novedad", "Promoción", "/cliente/inicio");

        assertEquals(List.of(10L, 12L), guardadas.stream().map(n -> n.getUsuario().getId()).toList());
    }

    @Test
    void sinClientesNoGuardaNada() {
        servicio.aClientes(TipoNotificacion.NOTICIA, "Novedad", "Promoción", null);
        assertTrue(guardadas.isEmpty());
    }

    @Test
    void recortaLosTextosQueNoCabenEnLaBaseDeDatos() {
        servicio.aUsuario(10L, TipoNotificacion.NOTICIA, "t".repeat(200), "m".repeat(600), null);

        Notificacion n = guardadas.get(0);
        assertEquals(150, n.getTitulo().length());
        assertTrue(n.getTitulo().endsWith("…"));
        assertEquals(500, n.getMensaje().length());
    }

    // ---- bandeja ----

    private Notificacion existente(long id, boolean leida) {
        Notificacion n = new Notificacion();
        n.setId(id);
        n.setTipo(TipoNotificacion.NOTICIA);
        n.setTitulo("Aviso " + id);
        n.setMensaje("Texto");
        n.setLeida(leida);
        return n;
    }

    @Test
    void listaTodasLasNotificacionesDeLaPersona() {
        when(notificaciones.findByUsuarioIdOrderByFechaDescIdDesc(any(), any()))
                .thenReturn(new PageImpl<>(List.of(existente(2, false), existente(1, true)), PageRequest.of(0, 20), 2));

        var pagina = servicio.listar(cliente, false, 0, 20);

        assertEquals(2, pagina.totalElements());
        assertEquals(List.of(2L, 1L), pagina.content().stream().map(n -> n.id()).toList());
        assertFalse(pagina.content().get(0).leida());
        assertTrue(pagina.content().get(1).leida());
    }

    @Test
    void conSoloNoLeidasUsaLaConsultaDeLasPendientes() {
        when(notificaciones.findByUsuarioIdAndLeidaFalseOrderByFechaDescIdDesc(any(), any()))
                .thenReturn(new PageImpl<>(List.of(existente(2, false)), PageRequest.of(0, 1), 1));

        var pagina = servicio.listar(cliente, true, 0, 1);

        assertEquals(1, pagina.totalElements());
        assertEquals(2L, pagina.content().get(0).id());
    }

    @Test
    void marcaUnaNotificacionComoLeida() {
        Notificacion n = existente(5, false);
        when(notificaciones.findByIdAndUsuarioId(5L, 10L)).thenReturn(Optional.of(n));

        var r = servicio.marcarLeida(cliente, 5L);

        assertTrue(n.isLeida());
        assertTrue(r.leida());
    }

    @Test
    void noMarcaLaNotificacionDeOtraPersona() {
        assertEquals(HttpStatus.NOT_FOUND, estadoDe(() -> servicio.marcarLeida(cliente, 5L)));
    }

    @Test
    void marcarTodasComoLeidasSoloAfectaALaPersonaQuePide() {
        List<Long> pedidos = new ArrayList<>();
        when(notificaciones.marcarTodasComoLeidas(any())).thenAnswer(i -> {
            pedidos.add(i.getArgument(0));
            return 3;
        });

        servicio.marcarTodasLeidas(cliente);

        assertEquals(List.of(10L), pedidos);
    }

    // ---- preferencias ----

    @Test
    void sinPreferenciasGuardadasSoloLaAppEstaActiva() {
        List<PreferenciaResponse> p = servicio.preferencias(cliente);

        assertEquals(List.of(CanalNotificacion.APP, CanalNotificacion.CORREO, CanalNotificacion.TELEGRAM),
                p.stream().map(PreferenciaResponse::canal).toList());
        assertEquals(List.of(true, false, false), p.stream().map(PreferenciaResponse::activo).toList());
    }

    @Test
    void activaElCorreoYDejaLosDemasCanalesComoEstaban() {
        var p = servicio.guardarPreferencias(cliente, List.of(new PreferenciaRequest(CanalNotificacion.CORREO, true, null)));

        assertEquals(1, preferenciasGuardadas.size());
        assertEquals(List.of(true, true, false), p.stream().map(PreferenciaResponse::activo).toList());
    }

    @Test
    void actualizaUnaPreferenciaQueYaExistia() {
        PreferenciaNotificacion app = new PreferenciaNotificacion(10L, CanalNotificacion.APP, true, null);
        when(preferencias.delUsuario(10L)).thenReturn(List.of(app));

        var p = servicio.guardarPreferencias(cliente, List.of(new PreferenciaRequest(CanalNotificacion.APP, false, null)));

        assertFalse(app.isActivo());
        assertFalse(p.get(0).activo());
    }

    @Test
    void telegramNecesitaElIdDeChatParaActivarse() {
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.guardarPreferencias(
                cliente, List.of(new PreferenciaRequest(CanalNotificacion.TELEGRAM, true, "  ")))));
        assertTrue(preferenciasGuardadas.isEmpty());
    }

    @Test
    void elIdDeChatDeTelegramSoloLlevaNumeros() {
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.guardarPreferencias(
                cliente, List.of(new PreferenciaRequest(CanalNotificacion.TELEGRAM, true, "@mi_usuario")))));

        var p = servicio.guardarPreferencias(
                cliente, List.of(new PreferenciaRequest(CanalNotificacion.TELEGRAM, true, " -100123456 ")));
        assertEquals("-100123456", p.get(2).telegramChatId());
        assertTrue(p.get(2).activo());
    }

    @Test
    void siNoSeEnviaElIdDeChatSeConservaElQueYaEstabaGuardado() {
        PreferenciaNotificacion t = new PreferenciaNotificacion(10L, CanalNotificacion.TELEGRAM, false, "555");
        when(preferencias.delUsuario(10L)).thenReturn(List.of(t));

        var p = servicio.guardarPreferencias(cliente, List.of(new PreferenciaRequest(CanalNotificacion.TELEGRAM, true, null)));

        assertEquals("555", p.get(2).telegramChatId());
        assertTrue(p.get(2).activo());
    }

    @Test
    void rechazaPreferenciasMalFormadas() {
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.guardarPreferencias(cliente, List.of())));
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.guardarPreferencias(cliente, null)));
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.guardarPreferencias(
                cliente, List.of(new PreferenciaRequest(null, true, null)))));
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.guardarPreferencias(
                cliente, List.of(new PreferenciaRequest(CanalNotificacion.APP, null, null)))));
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.guardarPreferencias(
                cliente, List.of(new PreferenciaRequest(CanalNotificacion.APP, true, null),
                        new PreferenciaRequest(CanalNotificacion.APP, false, null)))));
        assertTrue(preferenciasGuardadas.isEmpty());
    }
}
