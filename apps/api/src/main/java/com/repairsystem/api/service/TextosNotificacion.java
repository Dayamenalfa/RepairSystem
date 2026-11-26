package com.repairsystem.api.service;

import com.repairsystem.api.domain.Dispositivo;
import com.repairsystem.api.domain.EstadoOrden;

/** Frases que ven las personas en sus avisos. */
final class TextosNotificacion {

    private TextosNotificacion() {
    }

    static String estado(EstadoOrden estado) {
        return switch (estado) {
            case RECIBIDO -> "recibido en el taller";
            case EN_DIAGNOSTICO -> "en diagnóstico";
            case ESPERANDO_APROBACION -> "esperando tu aprobación";
            case EN_REPARACION -> "en reparación";
            case REPARADO -> "reparado y listo para entrega";
            case ENTREGADO -> "entregado";
            case CANCELADO -> "cancelado";
        };
    }

    static String equipo(Dispositivo d) {
        return d.getMarca() + " " + d.getModelo();
    }
}
