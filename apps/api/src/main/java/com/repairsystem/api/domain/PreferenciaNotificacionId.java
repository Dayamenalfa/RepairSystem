package com.repairsystem.api.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.io.Serializable;
import java.util.Objects;

/** Llave de la preferencia: una fila por persona y canal. */
@Embeddable
public class PreferenciaNotificacionId implements Serializable {

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(name = "canal", nullable = false, length = 10)
    private CanalNotificacion canal;

    protected PreferenciaNotificacionId() {
    }

    public PreferenciaNotificacionId(Long usuarioId, CanalNotificacion canal) {
        this.usuarioId = usuarioId;
        this.canal = canal;
    }

    public Long getUsuarioId() { return usuarioId; }

    public CanalNotificacion getCanal() { return canal; }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PreferenciaNotificacionId otro)) {
            return false;
        }
        return Objects.equals(usuarioId, otro.usuarioId) && canal == otro.canal;
    }

    @Override
    public int hashCode() {
        return Objects.hash(usuarioId, canal);
    }
}
