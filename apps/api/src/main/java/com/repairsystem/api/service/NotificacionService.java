package com.repairsystem.api.service;

import com.repairsystem.api.domain.CanalNotificacion;
import com.repairsystem.api.domain.EstadoUsuario;
import com.repairsystem.api.domain.Notificacion;
import com.repairsystem.api.domain.PreferenciaNotificacion;
import com.repairsystem.api.domain.PreferenciaNotificacionId;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.TipoNotificacion;
import com.repairsystem.api.domain.Verificacion;
import com.repairsystem.api.presentation.dto.NotificacionDtos.NotificacionResponse;
import com.repairsystem.api.presentation.dto.NotificacionDtos.PreferenciaRequest;
import com.repairsystem.api.presentation.dto.NotificacionDtos.PreferenciaResponse;
import com.repairsystem.api.presentation.dto.PageResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.ClienteRepository;
import com.repairsystem.api.repository.NotificacionRepository;
import com.repairsystem.api.repository.PreferenciaNotificacionRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.repository.UsuarioRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Avisos dentro de la app y preferencias de canal (RF-019). Hoy solo el canal APP se entrega; CORREO y
 * TELEGRAM se guardan como preferencia para cuando existan esos envíos.
 */
@Service
public class NotificacionService implements Notificador {

    private static final String TELEGRAM_ID = "-?\\d{1,20}";

    private final NotificacionRepository notificaciones;
    private final PreferenciaNotificacionRepository preferencias;
    private final TecnicoRepository tecnicos;
    private final ClienteRepository clientes;
    private final UsuarioRepository usuarios;

    public NotificacionService(
            NotificacionRepository notificaciones, PreferenciaNotificacionRepository preferencias,
            TecnicoRepository tecnicos, ClienteRepository clientes, UsuarioRepository usuarios) {
        this.notificaciones = notificaciones;
        this.preferencias = preferencias;
        this.tecnicos = tecnicos;
        this.clientes = clientes;
        this.usuarios = usuarios;
    }

    // ---- generar avisos (lo usan los demás servicios) ----

    @Override
    @Transactional
    public void aUsuario(Long usuarioId, TipoNotificacion tipo, String titulo, String mensaje, String enlaceInterno) {
        if (usuarioId == null || !recibeEnApp(usuarioId)) {
            return;
        }
        notificaciones.save(nueva(usuarioId, tipo, titulo, mensaje, enlaceInterno));
    }

    @Override
    @Transactional
    public void aTecnicos(TipoNotificacion tipo, String titulo, String mensaje, String enlaceInterno) {
        List<Long> destinatarios = tecnicos.findAllByVerificacion(Verificacion.APROBADO).stream()
                .map(Tecnico::getUsuario)
                .map(u -> u.getId())
                .toList();
        guardarPara(destinatarios, tipo, titulo, mensaje, enlaceInterno);
    }

    @Override
    @Transactional
    public void aClientes(TipoNotificacion tipo, String titulo, String mensaje, String enlaceInterno) {
        guardarPara(clientes.idsDeUsuario(EstadoUsuario.ACTIVO), tipo, titulo, mensaje, enlaceInterno);
    }

    private void guardarPara(
            List<Long> destinatarios, TipoNotificacion tipo, String titulo, String mensaje, String enlace) {
        Set<Long> sinApp = new HashSet<>(preferencias.usuariosConCanalInactivo(CanalNotificacion.APP));
        List<Notificacion> nuevas = new ArrayList<>();
        for (Long id : destinatarios.stream().distinct().toList()) {
            if (!sinApp.contains(id)) {
                nuevas.add(nueva(id, tipo, titulo, mensaje, enlace));
            }
        }
        if (!nuevas.isEmpty()) {
            notificaciones.saveAll(nuevas);
        }
    }

    private Notificacion nueva(Long usuarioId, TipoNotificacion tipo, String titulo, String mensaje, String enlace) {
        Notificacion n = new Notificacion();
        n.setUsuario(usuarios.getReferenceById(usuarioId));
        n.setTipo(tipo);
        n.setTitulo(recortar(titulo, 150));
        n.setMensaje(recortar(mensaje, 500));
        n.setEnlaceInterno(enlace);
        n.setLeida(false);
        return n;
    }

    private boolean recibeEnApp(Long usuarioId) {
        return preferencias.findById(new PreferenciaNotificacionId(usuarioId, CanalNotificacion.APP))
                .map(PreferenciaNotificacion::isActivo)
                .orElse(true);
    }

    // ---- bandeja de la persona ----

    @Transactional(readOnly = true)
    public PageResponse<NotificacionResponse> listar(AuthenticatedUser usuario, boolean soloNoLeidas, int page, int size) {
        var paginacion = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<Notificacion> resultado = soloNoLeidas
                ? notificaciones.findByUsuarioIdAndLeidaFalseOrderByFechaDescIdDesc(usuario.id(), paginacion)
                : notificaciones.findByUsuarioIdOrderByFechaDescIdDesc(usuario.id(), paginacion);
        return PageResponse.de(resultado, NotificacionResponse::de);
    }

    @Transactional
    public NotificacionResponse marcarLeida(AuthenticatedUser usuario, Long id) {
        Notificacion n = notificaciones.findByIdAndUsuarioId(id, usuario.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notificación no encontrada"));
        n.setLeida(true);
        return NotificacionResponse.de(n);
    }

    @Transactional
    public void marcarTodasLeidas(AuthenticatedUser usuario) {
        notificaciones.marcarTodasComoLeidas(usuario.id());
    }

    // ---- preferencias ----

    @Transactional(readOnly = true)
    public List<PreferenciaResponse> preferencias(AuthenticatedUser usuario) {
        Map<CanalNotificacion, PreferenciaNotificacion> guardadas = guardadas(usuario.id());
        return List.of(CanalNotificacion.values()).stream()
                .map(canal -> guardadas.containsKey(canal)
                        ? PreferenciaResponse.de(guardadas.get(canal))
                        : new PreferenciaResponse(canal, canal == CanalNotificacion.APP, null))
                .toList();
    }

    /** Actualiza solo los canales que llegan; los demás se quedan como estaban. */
    @Transactional
    public List<PreferenciaResponse> guardarPreferencias(AuthenticatedUser usuario, List<PreferenciaRequest> cambios) {
        if (cambios == null || cambios.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Envía al menos un canal");
        }
        Set<CanalNotificacion> vistos = new HashSet<>();
        for (PreferenciaRequest c : cambios) {
            if (c == null || c.canal() == null || c.activo() == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Cada canal necesita su nombre y si está activo");
            }
            if (!vistos.add(c.canal())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "El canal " + c.canal() + " viene repetido");
            }
        }
        Map<CanalNotificacion, PreferenciaNotificacion> guardadas = guardadas(usuario.id());
        for (PreferenciaRequest c : cambios) {
            PreferenciaNotificacion actual = guardadas.get(c.canal());
            String chat = c.canal() == CanalNotificacion.TELEGRAM ? chatDe(c, actual) : null;
            if (c.canal() == CanalNotificacion.TELEGRAM && c.activo() && chat == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Indica tu ID de chat de Telegram para activar ese canal");
            }
            PreferenciaNotificacion p = actual != null
                    ? actual
                    : new PreferenciaNotificacion(usuario.id(), c.canal(), c.activo(), chat);
            p.setActivo(c.activo());
            p.setTelegramChatId(chat);
            preferencias.save(p);
            guardadas.put(c.canal(), p);
        }
        return List.of(CanalNotificacion.values()).stream()
                .map(canal -> guardadas.containsKey(canal)
                        ? PreferenciaResponse.de(guardadas.get(canal))
                        : new PreferenciaResponse(canal, canal == CanalNotificacion.APP, null))
                .toList();
    }

    // ---- auxiliares ----

    private Map<CanalNotificacion, PreferenciaNotificacion> guardadas(Long usuarioId) {
        Map<CanalNotificacion, PreferenciaNotificacion> mapa = new EnumMap<>(CanalNotificacion.class);
        for (PreferenciaNotificacion p : preferencias.delUsuario(usuarioId)) {
            mapa.put(p.getCanal(), p);
        }
        return mapa;
    }

    /** El ID de chat nuevo, o el que ya estaba guardado si la petición no trae uno. */
    private static String chatDe(PreferenciaRequest c, PreferenciaNotificacion actual) {
        String nuevo = c.telegramChatId() == null ? null : c.telegramChatId().trim();
        if (nuevo != null && !nuevo.isEmpty()) {
            if (!nuevo.matches(TELEGRAM_ID)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "El ID de chat de Telegram solo lleva números");
            }
            return nuevo;
        }
        return actual == null ? null : actual.getTelegramChatId();
    }

    private static String recortar(String texto, int max) {
        if (texto == null) {
            return "";
        }
        return texto.length() <= max ? texto : texto.substring(0, max - 1) + "…";
    }
}
