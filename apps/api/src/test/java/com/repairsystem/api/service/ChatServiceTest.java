package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.repairsystem.api.domain.Cliente;
import com.repairsystem.api.domain.Conversacion;
import com.repairsystem.api.domain.Mensaje;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.TipoNotificacion;
import com.repairsystem.api.domain.Usuario;
import com.repairsystem.api.domain.Verificacion;
import com.repairsystem.api.presentation.dto.ChatDtos.ConversacionResponse;
import com.repairsystem.api.presentation.dto.ChatDtos.MensajeResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.ClienteRepository;
import com.repairsystem.api.repository.ConfiguracionTallerRepository;
import com.repairsystem.api.repository.ConversacionRepository;
import com.repairsystem.api.repository.MensajeRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ChatServiceTest {

    private final ConversacionRepository conversaciones = mock(ConversacionRepository.class);
    private final MensajeRepository mensajes = mock(MensajeRepository.class);
    private final ClienteRepository clientes = mock(ClienteRepository.class);
    private final TecnicoRepository tecnicos = mock(TecnicoRepository.class);
    private final RegistroNotificador notificador = new RegistroNotificador();
    private final ChatService servicio = new ChatService(
            conversaciones, mensajes, clientes, tecnicos,
            new ConfiguracionService(mock(ConfiguracionTallerRepository.class), tecnicos), notificador);

    private final AuthenticatedUser clienteUsuario = new AuthenticatedUser(10L, "c@demo.com", Rol.CLIENTE);
    private final AuthenticatedUser otroCliente = new AuthenticatedUser(11L, "o@demo.com", Rol.CLIENTE);
    private final AuthenticatedUser tecnicoUsuario = new AuthenticatedUser(20L, "t@demo.com", Rol.TECNICO);

    private final Cliente cliente = TestDatos.cliente(5L, 10L);
    private final Tecnico tecnico = new Tecnico();
    private final List<Conversacion> todas = new ArrayList<>();
    private final List<Mensaje> guardados = new ArrayList<>();
    private final List<Rol> marcados = new ArrayList<>();

    ChatServiceTest() {
        Usuario ut = new Usuario();
        ut.setId(20L);
        ut.setNombres("Tomás");
        ut.setApellidos("Taller");
        tecnico.setId(1L);
        tecnico.setUsuario(ut);
        tecnico.setVerificacion(Verificacion.APROBADO);

        when(tecnicos.findFirstByVerificacionOrderByIdAsc(Verificacion.APROBADO)).thenReturn(Optional.of(tecnico));
        when(tecnicos.findByUsuarioId(20L)).thenReturn(Optional.of(tecnico));
        when(clientes.findByUsuarioId(10L)).thenReturn(Optional.of(cliente));
        when(clientes.findById(5L)).thenReturn(Optional.of(cliente));

        when(conversaciones.save(any(Conversacion.class))).thenAnswer(i -> {
            Conversacion c = i.getArgument(0);
            if (c.getId() == null) {
                c.setId(100L + todas.size());
                todas.add(c);
            }
            return c;
        });
        when(conversaciones.findAll()).thenAnswer(i -> new ArrayList<>(todas));
        when(conversaciones.findById(anyLong())).thenAnswer(i -> {
            Long id = i.getArgument(0);
            return todas.stream().filter(c -> c.getId().equals(id)).findFirst();
        });
        when(conversaciones.findByClienteId(anyLong())).thenAnswer(i -> {
            Long id = i.getArgument(0);
            return todas.stream().filter(c -> c.getCliente().getId().equals(id)).findFirst();
        });

        when(mensajes.save(any(Mensaje.class))).thenAnswer(i -> {
            Mensaje m = i.getArgument(0);
            m.setId(500L + guardados.size());
            guardados.add(m);
            return m;
        });
        when(mensajes.countByConversacionIdAndRemitenteRolAndLeidoFalse(anyLong(), any(Rol.class))).thenAnswer(i -> {
            Long conv = i.getArgument(0);
            Rol rol = i.getArgument(1);
            return guardados.stream()
                    .filter(m -> m.getConversacion().getId().equals(conv) && m.getRemitenteRol() == rol && !m.isLeido())
                    .count();
        });
        when(mensajes.findFirstByConversacionIdOrderByFechaDescIdDesc(anyLong())).thenAnswer(i -> {
            Long conv = i.getArgument(0);
            Mensaje ultimo = null;
            for (Mensaje m : guardados) {
                if (m.getConversacion().getId().equals(conv)) {
                    ultimo = m;
                }
            }
            return Optional.ofNullable(ultimo);
        });
        when(mensajes.noLeidosPorConversacion(any(Rol.class))).thenAnswer(i -> {
            Rol rol = i.getArgument(0);
            List<Object[]> filas = new ArrayList<>();
            for (Conversacion c : todas) {
                long n = guardados.stream()
                        .filter(m -> m.getConversacion() == c && m.getRemitenteRol() == rol && !m.isLeido())
                        .count();
                if (n > 0) {
                    filas.add(new Object[] {c.getId(), n});
                }
            }
            return filas;
        });
        when(mensajes.marcarLeidos(anyLong(), any(Rol.class))).thenAnswer(i -> {
            Long conv = i.getArgument(0);
            Rol rol = i.getArgument(1);
            marcados.add(rol);
            guardados.stream()
                    .filter(m -> m.getConversacion().getId().equals(conv) && m.getRemitenteRol() == rol)
                    .forEach(m -> m.setLeido(true));
            return 1;
        });
    }

    private static ApiException error(Runnable r) {
        return assertThrows(ApiException.class, r::run);
    }

    private ConversacionResponse conversacionDelCliente() {
        return servicio.conversaciones(clienteUsuario).get(0);
    }

    @Test
    void laConversacionDelClienteSeCreaSolaLaPrimeraVez() {
        List<ConversacionResponse> lista = servicio.conversaciones(clienteUsuario);

        assertEquals(1, lista.size());
        assertEquals(5L, lista.get(0).clienteId());
        assertEquals("Carlos Demo", lista.get(0).clienteNombre());
        assertEquals(0, lista.get(0).noLeidos());
        assertEquals(1, todas.size());
        assertEquals(tecnico, todas.get(0).getTecnico());
    }

    @Test
    void pedirLaConversacionDosVecesNoCreaDos() {
        servicio.conversaciones(clienteUsuario);
        servicio.conversaciones(clienteUsuario);

        assertEquals(1, todas.size());
    }

    @Test
    void sinTecnicoAprobadoElClienteNoPuedeAbrirElChat() {
        when(tecnicos.findFirstByVerificacionOrderByIdAsc(Verificacion.APROBADO)).thenReturn(Optional.empty());

        assertEquals(HttpStatus.NOT_FOUND, error(() -> servicio.conversaciones(clienteUsuario)).getStatus());
    }

    @Test
    void elTecnicoAbreLaConversacionConUnCliente() {
        ConversacionResponse r = servicio.abrir(tecnicoUsuario, 5L);

        assertEquals(5L, r.clienteId());
        assertEquals(1, todas.size());
        assertEquals(r.id(), servicio.abrir(tecnicoUsuario, 5L).id());
        assertEquals(1, todas.size());
    }

    @Test
    void abrirConUnClienteQueNoExisteDaNoEncontrado() {
        assertEquals(HttpStatus.NOT_FOUND, error(() -> servicio.abrir(tecnicoUsuario, 99L)).getStatus());
    }

    @Test
    void elClienteEnviaYElTecnicoRecibeElAviso() {
        Long id = conversacionDelCliente().id();

        MensajeResponse m = servicio.enviar(clienteUsuario, id, "  Hola, ¿ya está mi celular?  ");

        assertEquals("Hola, ¿ya está mi celular?", m.texto());
        assertEquals(Rol.CLIENTE, m.remitenteRol());
        assertFalse(m.leido());
        assertEquals(id, m.conversacionId());
        var avisos = notificador.de(TipoNotificacion.MENSAJE_NUEVO);
        assertEquals(1, avisos.size());
        assertEquals(20L, avisos.get(0).usuarioId());
        assertEquals("/taller/chat", avisos.get(0).enlace());
        assertTrue(avisos.get(0).titulo().contains("Carlos Demo"));
    }

    @Test
    void elTecnicoEnviaYElClienteRecibeElAviso() {
        Long id = conversacionDelCliente().id();

        servicio.enviar(tecnicoUsuario, id, "Ya quedó listo");

        var avisos = notificador.de(TipoNotificacion.MENSAJE_NUEVO);
        assertEquals(1, avisos.size());
        assertEquals(10L, avisos.get(0).usuarioId());
        assertEquals("/cliente/chat", avisos.get(0).enlace());
    }

    @Test
    void unaRafagaDeMensajesSoloAvisaUnaVez() {
        Long id = conversacionDelCliente().id();

        servicio.enviar(clienteUsuario, id, "Uno");
        servicio.enviar(clienteUsuario, id, "Dos");
        servicio.enviar(clienteUsuario, id, "Tres");

        assertEquals(1, notificador.de(TipoNotificacion.MENSAJE_NUEVO).size());
    }

    @Test
    void despuesDeQueLoLeenSeVuelveAAvisar() {
        Long id = conversacionDelCliente().id();
        servicio.enviar(clienteUsuario, id, "Uno");
        servicio.marcarLeido(tecnicoUsuario, id);

        servicio.enviar(clienteUsuario, id, "Dos");

        assertEquals(2, notificador.de(TipoNotificacion.MENSAJE_NUEVO).size());
    }

    @Test
    void unMensajeVacioSeRechaza() {
        Long id = conversacionDelCliente().id();

        assertEquals(HttpStatus.BAD_REQUEST, error(() -> servicio.enviar(clienteUsuario, id, "   ")).getStatus());
        assertTrue(guardados.isEmpty());
    }

    @Test
    void enviarActualizaLaFechaDeLaConversacion() {
        Long id = conversacionDelCliente().id();

        MensajeResponse m = servicio.enviar(clienteUsuario, id, "Hola");

        assertEquals(m.fecha(), todas.get(0).getUltimoMensajeFecha());
    }

    @Test
    void unClienteNoVeLaConversacionDeOtro() {
        Long id = conversacionDelCliente().id();

        assertEquals(HttpStatus.NOT_FOUND, error(() -> servicio.enviar(otroCliente, id, "Hola")).getStatus());
        assertEquals(HttpStatus.NOT_FOUND, error(() -> servicio.marcarLeido(otroCliente, id)).getStatus());
        assertEquals(HttpStatus.NOT_FOUND, error(() -> servicio.mensajes(otroCliente, id, 0, 20)).getStatus());
    }

    @Test
    void unaConversacionInexistenteDaNoEncontrado() {
        assertEquals(HttpStatus.NOT_FOUND, error(() -> servicio.enviar(tecnicoUsuario, 999L, "Hola")).getStatus());
    }

    @Test
    void elClienteVeCuantosMensajesDelTallerLeFaltanPorLeer() {
        Long id = conversacionDelCliente().id();
        servicio.enviar(tecnicoUsuario, id, "Uno");
        servicio.enviar(tecnicoUsuario, id, "Dos");
        servicio.enviar(clienteUsuario, id, "Respuesta");

        ConversacionResponse r = conversacionDelCliente();

        assertEquals(2, r.noLeidos());
        assertEquals("Respuesta", r.ultimoMensaje());
    }

    @Test
    void elTecnicoVeCuantosMensajesDelClienteLeFaltanPorLeer() {
        Long id = conversacionDelCliente().id();
        servicio.enviar(clienteUsuario, id, "Uno");
        servicio.enviar(clienteUsuario, id, "Dos");
        servicio.enviar(tecnicoUsuario, id, "Hola");

        List<ConversacionResponse> lista = servicio.conversaciones(tecnicoUsuario);

        assertEquals(1, lista.size());
        assertEquals(2, lista.get(0).noLeidos());
    }

    @Test
    void marcarLeidoSoloMarcaLoQueEscribioLaOtraPersona() {
        Long id = conversacionDelCliente().id();
        servicio.enviar(clienteUsuario, id, "Del cliente");
        servicio.enviar(tecnicoUsuario, id, "Del taller");

        servicio.marcarLeido(tecnicoUsuario, id);

        assertEquals(List.of(Rol.CLIENTE), marcados);
        assertEquals(0, servicio.conversaciones(tecnicoUsuario).get(0).noLeidos());
        assertEquals(1, conversacionDelCliente().noLeidos());

        servicio.marcarLeido(clienteUsuario, id);
        assertEquals(List.of(Rol.CLIENTE, Rol.TECNICO), marcados);
        assertEquals(0, conversacionDelCliente().noLeidos());
    }

    @Test
    void laVistaPreviaSeRecortaACienCaracteres() {
        Long id = conversacionDelCliente().id();
        servicio.enviar(clienteUsuario, id, "a".repeat(300));

        String vista = conversacionDelCliente().ultimoMensaje();

        assertEquals(100, vista.length());
        assertTrue(vista.endsWith("…"));
    }

    @Test
    void elTecnicoVeLasConversacionesConLaMasRecientePrimero() {
        Cliente c2 = TestDatos.cliente(6L, 11L);
        when(clientes.findByUsuarioId(11L)).thenReturn(Optional.of(c2));
        Long idPrimero = conversacionDelCliente().id();
        Long idSegundo = servicio.conversaciones(otroCliente).get(0).id();
        Cliente c3 = TestDatos.cliente(7L, 12L);
        when(clientes.findById(7L)).thenReturn(Optional.of(c3));
        Long idSinMensajes = servicio.abrir(tecnicoUsuario, 7L).id();
        servicio.enviar(clienteUsuario, idPrimero, "Antiguo");
        todas.get(0).setUltimoMensajeFecha(Instant.parse("2026-11-20T10:00:00Z"));
        servicio.enviar(otroCliente, idSegundo, "Nuevo");
        todas.get(1).setUltimoMensajeFecha(Instant.parse("2026-11-25T10:00:00Z"));

        List<Long> orden = servicio.conversaciones(tecnicoUsuario).stream().map(ConversacionResponse::id).toList();

        assertEquals(List.of(idSegundo, idPrimero, idSinMensajes), orden);
    }
}
