package com.repairsystem.api.service;

import com.repairsystem.api.domain.Cliente;
import com.repairsystem.api.domain.Conversacion;
import com.repairsystem.api.domain.Mensaje;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.TipoNotificacion;
import com.repairsystem.api.presentation.dto.ChatDtos.ConversacionResponse;
import com.repairsystem.api.presentation.dto.ChatDtos.MensajeResponse;
import com.repairsystem.api.presentation.dto.PageResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.ClienteRepository;
import com.repairsystem.api.repository.ConversacionRepository;
import com.repairsystem.api.repository.MensajeRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Chat entre el técnico y cada cliente (RF-012, D-11): una conversación por cliente, con consulta periódica.
 * La conversación del cliente se crea sola la primera vez que la pide.
 */
@Service
public class ChatService {

    private static final int VISTA_PREVIA = 100;

    private final ConversacionRepository conversaciones;
    private final MensajeRepository mensajes;
    private final ClienteRepository clientes;
    private final TecnicoRepository tecnicos;
    private final ConfiguracionService configuracion;
    private final Notificador notificador;

    public ChatService(
            ConversacionRepository conversaciones, MensajeRepository mensajes, ClienteRepository clientes,
            TecnicoRepository tecnicos, ConfiguracionService configuracion, Notificador notificador) {
        this.conversaciones = conversaciones;
        this.mensajes = mensajes;
        this.clientes = clientes;
        this.tecnicos = tecnicos;
        this.configuracion = configuracion;
        this.notificador = notificador;
    }

    /** El cliente recibe solo la suya (la crea si no existe). El técnico recibe todas, la más reciente primero. */
    @Transactional
    public List<ConversacionResponse> conversaciones(AuthenticatedUser usuario) {
        if (usuario.rol() == Rol.CLIENTE) {
            Conversacion propia = propiaOCrear(usuario);
            return List.of(aRespuesta(propia, mensajes.countByConversacionIdAndRemitenteRolAndLeidoFalse(
                    propia.getId(), Rol.TECNICO)));
        }
        Map<Long, Long> sinLeer = new HashMap<>();
        for (Object[] fila : mensajes.noLeidosPorConversacion(Rol.CLIENTE)) {
            sinLeer.put(((Number) fila[0]).longValue(), ((Number) fila[1]).longValue());
        }
        return conversaciones.findAll().stream()
                .sorted(Comparator
                        .comparing(Conversacion::getUltimoMensajeFecha, Comparator.nullsLast(Comparator.<Instant>reverseOrder()))
                        .thenComparing(Conversacion::getId, Comparator.nullsLast(Comparator.<Long>reverseOrder())))
                .map(c -> aRespuesta(c, sinLeer.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    /** El técnico abre (o encuentra) la conversación con un cliente, por ejemplo para escribirle primero. */
    @Transactional
    public ConversacionResponse abrir(AuthenticatedUser usuario, Long clienteId) {
        Cliente cliente = clientes.findById(clienteId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cliente no encontrado"));
        Conversacion c = conversaciones.findByClienteId(clienteId).orElse(null);
        if (c == null) {
            Tecnico tecnico = tecnicos.findByUsuarioId(usuario.id())
                    .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Tu usuario no tiene perfil de técnico"));
            c = nueva(cliente, tecnico);
        }
        return aRespuesta(c, mensajes.countByConversacionIdAndRemitenteRolAndLeidoFalse(c.getId(), Rol.CLIENTE));
    }

    /** Mensajes de la conversación, los más recientes primero. */
    @Transactional(readOnly = true)
    public PageResponse<MensajeResponse> mensajes(AuthenticatedUser usuario, Long conversacionId, int page, int size) {
        visible(usuario, conversacionId);
        var paginacion = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        return PageResponse.de(
                mensajes.findByConversacionIdOrderByFechaDescIdDesc(conversacionId, paginacion), MensajeResponse::de);
    }

    @Transactional
    public MensajeResponse enviar(AuthenticatedUser usuario, Long conversacionId, String texto) {
        Conversacion c = visible(usuario, conversacionId);
        String limpio = texto == null ? "" : texto.trim();
        if (limpio.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Escribe un mensaje");
        }
        Rol remitente = usuario.rol();
        // Solo se avisa del primer mensaje sin leer: una ráfaga de mensajes no llena la campana.
        boolean avisar = mensajes.countByConversacionIdAndRemitenteRolAndLeidoFalse(c.getId(), remitente) == 0;

        Mensaje m = new Mensaje();
        m.setConversacion(c);
        m.setRemitenteRol(remitente);
        m.setTexto(limpio);
        m.setFecha(Instant.now());
        m.setLeido(false);
        m = mensajes.save(m);
        c.setUltimoMensajeFecha(m.getFecha());

        if (avisar) {
            avisarAlOtro(c, remitente, limpio);
        }
        return MensajeResponse.de(m);
    }

    /** Marca como leídos los mensajes que escribió la otra persona. */
    @Transactional
    public void marcarLeido(AuthenticatedUser usuario, Long conversacionId) {
        visible(usuario, conversacionId);
        mensajes.marcarLeidos(conversacionId, usuario.rol() == Rol.CLIENTE ? Rol.TECNICO : Rol.CLIENTE);
    }

    // ---- auxiliares ----

    private void avisarAlOtro(Conversacion c, Rol remitente, String texto) {
        String vista = recortar(texto);
        if (remitente == Rol.CLIENTE) {
            var u = c.getCliente().getUsuario();
            notificador.aUsuario(c.getTecnico().getUsuario().getId(), TipoNotificacion.MENSAJE_NUEVO,
                    "Nuevo mensaje de " + u.getNombres() + " " + u.getApellidos(), vista, "/taller/chat");
        } else {
            notificador.aUsuario(c.getCliente().getUsuario().getId(), TipoNotificacion.MENSAJE_NUEVO,
                    "Nuevo mensaje del taller", vista, "/cliente/chat");
        }
    }

    private Conversacion propiaOCrear(AuthenticatedUser usuario) {
        Cliente cliente = clientes.findByUsuarioId(usuario.id())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Tu usuario no tiene perfil de cliente"));
        return conversaciones.findByClienteId(cliente.getId())
                .orElseGet(() -> nueva(cliente, configuracion.tecnicoDelTaller()));
    }

    private Conversacion nueva(Cliente cliente, Tecnico tecnico) {
        Conversacion c = new Conversacion();
        c.setCliente(cliente);
        c.setTecnico(tecnico);
        return conversaciones.save(c);
    }

    /** Un cliente solo ve su conversación; el técnico, todas. */
    private Conversacion visible(AuthenticatedUser usuario, Long id) {
        Conversacion c = conversaciones.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Conversación no encontrada"));
        if (usuario.rol() == Rol.CLIENTE && !c.getCliente().getUsuario().getId().equals(usuario.id())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Conversación no encontrada");
        }
        return c;
    }

    private ConversacionResponse aRespuesta(Conversacion c, long noLeidos) {
        var u = c.getCliente().getUsuario();
        String ultimo = mensajes.findFirstByConversacionIdOrderByFechaDescIdDesc(c.getId())
                .map(m -> recortar(m.getTexto()))
                .orElse(null);
        return new ConversacionResponse(
                c.getId(), c.getCliente().getId(), u.getNombres() + " " + u.getApellidos(), ultimo, noLeidos,
                c.getUltimoMensajeFecha());
    }

    private static String recortar(String texto) {
        return texto.length() <= VISTA_PREVIA ? texto : texto.substring(0, VISTA_PREVIA - 1) + "…";
    }
}
