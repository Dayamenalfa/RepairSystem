package com.repairsystem.api.domain;

import jakarta.persistence.*;

/** Si una persona quiere recibir avisos por un canal. Sin fila, se usan los valores por defecto. */
@Entity
@Table(name = "preferencia_notificacion")
public class PreferenciaNotificacion {

    @EmbeddedId
    private PreferenciaNotificacionId id;

    @Column(nullable = false)
    private boolean activo;

    @Column(length = 40)
    private String telegramChatId;

    protected PreferenciaNotificacion() {
    }

    public PreferenciaNotificacion(Long usuarioId, CanalNotificacion canal, boolean activo, String telegramChatId) {
        this.id = new PreferenciaNotificacionId(usuarioId, canal);
        this.activo = activo;
        this.telegramChatId = telegramChatId;
    }

    public PreferenciaNotificacionId getId() { return id; }

    public CanalNotificacion getCanal() { return id.getCanal(); }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    public String getTelegramChatId() { return telegramChatId; }
    public void setTelegramChatId(String telegramChatId) { this.telegramChatId = telegramChatId; }
}
