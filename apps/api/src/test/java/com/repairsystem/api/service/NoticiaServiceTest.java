package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.repairsystem.api.domain.Noticia;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.TipoNoticia;
import com.repairsystem.api.domain.TipoNotificacion;
import com.repairsystem.api.presentation.dto.NoticiaDtos.NoticiaRequest;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.NoticiaRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class NoticiaServiceTest {

    private final NoticiaRepository noticias = mock(NoticiaRepository.class);
    private final TecnicoRepository tecnicos = mock(TecnicoRepository.class);
    private final RegistroNotificador notificador = new RegistroNotificador();
    private final NoticiaService servicio = new NoticiaService(noticias, tecnicos, notificador);

    private final AuthenticatedUser tecnicoUsuario = new AuthenticatedUser(20L, "t@demo.com", Rol.TECNICO);
    private final AuthenticatedUser clienteUsuario = new AuthenticatedUser(10L, "c@demo.com", Rol.CLIENTE);
    private final List<Noticia> guardadas = new ArrayList<>();

    NoticiaServiceTest() {
        Tecnico t = new Tecnico();
        t.setId(1L);
        when(tecnicos.findByUsuarioId(20L)).thenReturn(Optional.of(t));
        when(noticias.idsVistosPor(any())).thenReturn(List.of());
        when(noticias.save(any(Noticia.class))).thenAnswer(i -> {
            Noticia n = i.getArgument(0);
            if (n.getId() == null) {
                n.setId(4L);
            }
            guardadas.add(n);
            return n;
        });
    }

    private static NoticiaRequest pedido(Instant vigenteHasta) {
        return pedido(null, vigenteHasta);
    }

    private static NoticiaRequest pedido(TipoNoticia tipo, Instant vigenteHasta) {
        return new NoticiaRequest("  Revisión gratis  ", " Esta semana revisamos tu consola. ", tipo, "  ",
                "https://img.test/a.png", vigenteHasta);
    }

    private static Noticia noticia(long id, Instant desde, Instant hasta) {
        Noticia n = new Noticia();
        n.setId(id);
        n.setTitulo("Noticia " + id);
        n.setTexto("Texto");
        n.setPublicadaDesde(desde);
        n.setVigenteHasta(hasta);
        n.setActiva(true);
        return n;
    }

    private static HttpStatus estadoDe(Runnable accion) {
        return assertThrows(ApiException.class, accion::run).getStatus();
    }

    // ---- crear ----

    @Test
    void creaLaNoticiaLimpiaYAvisaATodosLosClientes() {
        Instant hasta = Instant.now().plus(10, ChronoUnit.DAYS);

        var r = servicio.crear(tecnicoUsuario, pedido(hasta));

        assertEquals(4L, r.id());
        assertEquals("Revisión gratis", r.titulo());
        assertEquals("Esta semana revisamos tu consola.", r.texto());
        assertNull(r.enlace());
        assertEquals("https://img.test/a.png", r.imagenUrl());
        assertEquals(hasta, r.vigenteHasta());
        assertTrue(r.vigente());
        assertNotNull(r.publicadaDesde());

        var avisos = notificador.de(TipoNotificacion.NOTICIA);
        assertEquals(1, avisos.size());
        assertEquals(RegistroNotificador.Destino.CLIENTES, avisos.get(0).destino());
        assertEquals("Novedad del taller: Revisión gratis", avisos.get(0).titulo());
        assertEquals("/cliente/inicio", avisos.get(0).enlace());
    }

    @Test
    void laVigenciaDebeSerFuturaYNoSeGuardaNiSeAvisaSiNoLoEs() {
        assertEquals(HttpStatus.BAD_REQUEST,
                estadoDe(() -> servicio.crear(tecnicoUsuario, pedido(Instant.now().minus(1, ChronoUnit.HOURS)))));
        assertTrue(guardadas.isEmpty());
        assertTrue(notificador.avisos.isEmpty());
    }

    @Test
    void sinVigenciaLaNoticiaNoVence() {
        assertNull(servicio.crear(tecnicoUsuario, pedido(null)).vigenteHasta());
    }

    @Test
    void unUsuarioSinPerfilDeTecnicoNoPuedePublicar() {
        var otro = new AuthenticatedUser(99L, "x@demo.com", Rol.TECNICO);
        assertEquals(HttpStatus.FORBIDDEN, estadoDe(() -> servicio.crear(otro, pedido(null))));
    }

    // ---- listar ----

    @Test
    void elClienteSoloVeLasVigentesYElTecnicoVeTodas() {
        Instant ahora = Instant.now();
        Noticia vigente = noticia(1, ahora.minus(2, ChronoUnit.DAYS), null);
        Noticia conVigencia = noticia(2, ahora.minus(1, ChronoUnit.DAYS), ahora.plus(3, ChronoUnit.DAYS));
        Noticia vencida = noticia(3, ahora.minus(10, ChronoUnit.DAYS), ahora.minus(1, ChronoUnit.DAYS));
        Noticia programada = noticia(4, ahora.plus(2, ChronoUnit.DAYS), null);
        when(noticias.findByActivaTrueOrderByPublicadaDesdeDescIdDesc())
                .thenReturn(List.of(programada, conVigencia, vigente, vencida));

        var delCliente = servicio.listar(clienteUsuario);
        assertEquals(List.of(2L, 1L), delCliente.stream().map(n -> n.id()).toList());

        var delTecnico = servicio.listar(tecnicoUsuario);
        assertEquals(List.of(4L, 2L, 1L, 3L), delTecnico.stream().map(n -> n.id()).toList());
        assertEquals(List.of(false, true, true, false), delTecnico.stream().map(n -> n.vigente()).toList());
    }

    @Test
    void elClienteVeComoMaximoCincuentaNoticias() {
        Instant ahora = Instant.now();
        List<Noticia> muchas = new ArrayList<>();
        for (long i = 1; i <= 60; i++) {
            muchas.add(noticia(i, ahora.minus(i, ChronoUnit.HOURS), null));
        }
        when(noticias.findByActivaTrueOrderByPublicadaDesdeDescIdDesc()).thenReturn(muchas);

        assertEquals(50, servicio.listar(clienteUsuario).size());
        assertEquals(60, servicio.listar(tecnicoUsuario).size());
    }

    // ---- actualizar y eliminar ----

    @Test
    void actualizaLosCamposPeroConservaLaFechaDePublicacion() {
        Instant publicada = Instant.now().minus(5, ChronoUnit.DAYS);
        Noticia n = noticia(7, publicada, null);
        when(noticias.findById(7L)).thenReturn(Optional.of(n));

        var r = servicio.actualizar(7L, pedido(null));

        assertEquals("Revisión gratis", n.getTitulo());
        assertEquals("Revisión gratis", r.titulo());
        assertEquals(publicada, n.getPublicadaDesde());
    }

    @Test
    void noActualizaUnaNoticiaInexistenteOBorrada() {
        assertEquals(HttpStatus.NOT_FOUND, estadoDe(() -> servicio.actualizar(7L, pedido(null))));

        Noticia borrada = noticia(8, Instant.now(), null);
        borrada.setActiva(false);
        when(noticias.findById(8L)).thenReturn(Optional.of(borrada));
        assertEquals(HttpStatus.NOT_FOUND, estadoDe(() -> servicio.actualizar(8L, pedido(null))));
    }

    @Test
    void eliminarSoloDesactivaLaNoticia() {
        Noticia n = noticia(7, Instant.now().minus(1, ChronoUnit.DAYS), null);
        when(noticias.findById(7L)).thenReturn(Optional.of(n));

        servicio.eliminar(7L);

        assertFalse(n.isActiva());
        assertEquals(HttpStatus.NOT_FOUND, estadoDe(() -> servicio.eliminar(7L)));
        assertEquals(HttpStatus.NOT_FOUND, estadoDe(() -> servicio.eliminar(404L)));
    }

    // ---- tipo de noticia ----

    @Test
    void unaNoticiaNuevaSinTipoEsNovedadYConTipoLoConserva() {
        assertEquals(TipoNoticia.NOVEDAD, servicio.crear(tecnicoUsuario, pedido(null)).tipo());
        assertEquals(TipoNoticia.PROMOCION, servicio.crear(tecnicoUsuario, pedido(TipoNoticia.PROMOCION, null)).tipo());
    }

    @Test
    void alEditarSinTipoSeConservaElQueTeniaYConTipoSeCambia() {
        Noticia n = noticia(7, Instant.now().minus(1, ChronoUnit.DAYS), null);
        n.setTipo(TipoNoticia.CONSEJO);
        when(noticias.findById(7L)).thenReturn(Optional.of(n));

        assertEquals(TipoNoticia.CONSEJO, servicio.actualizar(7L, pedido(null)).tipo());
        assertEquals(TipoNoticia.AVISO, servicio.actualizar(7L, pedido(TipoNoticia.AVISO, null)).tipo());
        assertEquals(TipoNoticia.AVISO, n.getTipo());
    }

    // ---- noticias nuevas (sin ver) ----

    @Test
    void alClienteLeSalenComoNuevasSoloLasQueNoHaVisto() {
        Instant ahora = Instant.now();
        Noticia vista = noticia(1, ahora.minus(3, ChronoUnit.DAYS), null);
        Noticia sinVer = noticia(2, ahora.minus(1, ChronoUnit.DAYS), null);
        when(noticias.findByActivaTrueOrderByPublicadaDesdeDescIdDesc()).thenReturn(List.of(sinVer, vista));
        when(noticias.idsVistosPor(10L)).thenReturn(List.of(1L));

        var r = servicio.listar(clienteUsuario);

        assertEquals(List.of(2L, 1L), r.stream().map(n -> n.id()).toList());
        assertEquals(List.of(true, false), r.stream().map(n -> n.nueva()).toList());
    }

    @Test
    void alTecnicoNingunaNoticiaLeSaleComoNuevaNiSeConsultanLasVistas() {
        Noticia n = noticia(2, Instant.now().minus(1, ChronoUnit.DAYS), null);
        when(noticias.findByActivaTrueOrderByPublicadaDesdeDescIdDesc()).thenReturn(List.of(n));

        assertFalse(servicio.listar(tecnicoUsuario).get(0).nueva());
        verify(noticias, never()).idsVistosPor(any());
    }

    @Test
    void laRespuestaAlPublicarOEditarNoMarcaLaNoticiaComoNueva() {
        assertFalse(servicio.crear(tecnicoUsuario, pedido(null)).nueva());
    }

    @Test
    void marcarVistaGuardaLaNoticiaVigenteParaEseCliente() {
        Noticia n = noticia(5, Instant.now().minus(1, ChronoUnit.DAYS), null);
        when(noticias.findById(5L)).thenReturn(Optional.of(n));

        servicio.marcarVista(clienteUsuario, 5L);

        verify(noticias).marcarVista(10L, 5L);
    }

    @Test
    void noSePuedeMarcarVistaUnaNoticiaInexistenteBorradaOVencida() {
        Noticia borrada = noticia(6, Instant.now().minus(2, ChronoUnit.DAYS), null);
        borrada.setActiva(false);
        Noticia vencida = noticia(7, Instant.now().minus(5, ChronoUnit.DAYS), Instant.now().minus(1, ChronoUnit.DAYS));
        when(noticias.findById(6L)).thenReturn(Optional.of(borrada));
        when(noticias.findById(7L)).thenReturn(Optional.of(vencida));

        assertEquals(HttpStatus.NOT_FOUND, estadoDe(() -> servicio.marcarVista(clienteUsuario, 404L)));
        assertEquals(HttpStatus.NOT_FOUND, estadoDe(() -> servicio.marcarVista(clienteUsuario, 6L)));
        assertEquals(HttpStatus.NOT_FOUND, estadoDe(() -> servicio.marcarVista(clienteUsuario, 7L)));
        verify(noticias, never()).marcarVista(any(), any());
    }

    @Test
    void marcarTodasVistasSoloMarcaLasVigentes() {
        Instant ahora = Instant.now();
        Noticia vigente1 = noticia(1, ahora.minus(1, ChronoUnit.DAYS), null);
        Noticia vigente2 = noticia(2, ahora.minus(2, ChronoUnit.DAYS), ahora.plus(1, ChronoUnit.DAYS));
        Noticia vencida = noticia(3, ahora.minus(9, ChronoUnit.DAYS), ahora.minus(1, ChronoUnit.DAYS));
        Noticia programada = noticia(4, ahora.plus(2, ChronoUnit.DAYS), null);
        when(noticias.findByActivaTrueOrderByPublicadaDesdeDescIdDesc())
                .thenReturn(List.of(programada, vigente1, vigente2, vencida));

        servicio.marcarTodasVistas(clienteUsuario);

        verify(noticias).marcarVista(10L, 1L);
        verify(noticias).marcarVista(10L, 2L);
        verify(noticias, never()).marcarVista(10L, 3L);
        verify(noticias, never()).marcarVista(10L, 4L);
    }
}
