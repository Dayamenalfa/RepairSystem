package com.repairsystem.api.service;

import com.repairsystem.api.domain.CanalNotificacion;
import com.repairsystem.api.domain.EstadoUsuario;
import com.repairsystem.api.domain.PreferenciaNotificacion;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.TipoNotificacion;
import com.repairsystem.api.domain.Usuario;
import com.repairsystem.api.repository.PreferenciaNotificacionRepository;
import com.repairsystem.api.repository.UsuarioRepository;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

/**
 * Es el {@link Notificador} que usan los demás servicios (RF-019). Primero guarda el aviso en la app, como siempre
 * ({@link NotificacionService}), y después, a quien encendió esos canales en su perfil, también se lo manda por
 * correo y por Telegram. Los canales de fuera son un extra: si algo falla se anota en el registro y el aviso en la
 * app ya quedó guardado, así que nunca se cae la operación que lo originó.
 */
@Primary
@Service
public class NotificadorMultiCanal implements Notificador {

    private static final Logger log = LoggerFactory.getLogger(NotificadorMultiCanal.class);

    private final NotificacionService enApp;
    private final PreferenciaNotificacionRepository preferencias;
    private final UsuarioRepository usuarios;
    private final CorreoSender correo;
    private final TelegramEnvio telegram;
    private final String urlPublica;

    public NotificadorMultiCanal(
            NotificacionService enApp,
            PreferenciaNotificacionRepository preferencias,
            UsuarioRepository usuarios,
            CorreoSender correo,
            TelegramEnvio telegram,
            @Value("${app.public-url:}") String urlPublica) {
        this.enApp = enApp;
        this.preferencias = preferencias;
        this.usuarios = usuarios;
        this.correo = correo;
        this.telegram = telegram;
        this.urlPublica = urlPublica == null ? "" : urlPublica.trim().replaceAll("/+$", "");
    }

    @Override
    public void aUsuario(Long usuarioId, TipoNotificacion tipo, String titulo, String mensaje, String enlaceInterno) {
        enApp.aUsuario(usuarioId, tipo, titulo, mensaje, enlaceInterno);
        if (usuarioId != null) {
            avisarFuera(usuarioId, null, titulo, mensaje, enlaceInterno);
        }
    }

    @Override
    public void aTecnicos(TipoNotificacion tipo, String titulo, String mensaje, String enlaceInterno) {
        enApp.aTecnicos(tipo, titulo, mensaje, enlaceInterno);
        avisarFuera(null, Rol.TECNICO, titulo, mensaje, enlaceInterno);
    }

    @Override
    public void aClientes(TipoNotificacion tipo, String titulo, String mensaje, String enlaceInterno) {
        enApp.aClientes(tipo, titulo, mensaje, enlaceInterno);
        avisarFuera(null, Rol.CLIENTE, titulo, mensaje, enlaceInterno);
    }

    /**
     * Manda el aviso por correo y Telegram a quien lo pidió. {@code soloUsuarioId} limita a una persona;
     * si es nulo se avisa a todos los que tengan {@code rolDestino}.
     */
    private void avisarFuera(Long soloUsuarioId, Rol rolDestino, String titulo, String mensaje, String enlace) {
        try {
            Map<Long, PreferenciaNotificacion> conCorreo = activas(CanalNotificacion.CORREO);
            Map<Long, PreferenciaNotificacion> conTelegram =
                    telegram.disponible() ? activas(CanalNotificacion.TELEGRAM) : Map.of();
            Set<Long> candidatos = new HashSet<>(conCorreo.keySet());
            candidatos.addAll(conTelegram.keySet());
            if (soloUsuarioId != null) {
                candidatos.retainAll(Set.of(soloUsuarioId));
            }
            if (candidatos.isEmpty()) {
                return;
            }
            String texto = mensaje + (urlPublica.isEmpty() ? "" : "\n\nVer en RepairSystem: " + urlPublica + (enlace == null ? "" : enlace));
            for (Usuario u : usuarios.findAllById(candidatos)) {
                if (u.getEstado() != EstadoUsuario.ACTIVO || (rolDestino != null && u.getRol() != rolDestino)) {
                    continue;
                }
                if (conCorreo.containsKey(u.getId())) {
                    correo.enviar(u.getEmail(), "RepairSystem: " + titulo, texto);
                }
                PreferenciaNotificacion t = conTelegram.get(u.getId());
                if (t != null) {
                    telegram.enviar(t.getTelegramChatId(), titulo + "\n" + texto);
                }
            }
        } catch (Exception e) {
            log.warn("No se pudo avisar por correo o Telegram: {}", e.toString());
        }
    }

    private Map<Long, PreferenciaNotificacion> activas(CanalNotificacion canal) {
        Map<Long, PreferenciaNotificacion> porUsuario = new HashMap<>();
        for (PreferenciaNotificacion p : preferencias.activasDelCanal(canal)) {
            porUsuario.put(p.getId().getUsuarioId(), p);
        }
        return porUsuario;
    }
}
