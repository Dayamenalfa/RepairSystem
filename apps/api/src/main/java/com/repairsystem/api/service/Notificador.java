package com.repairsystem.api.service;

import com.repairsystem.api.domain.TipoNotificacion;

/**
 * Cómo avisan los demás servicios a una persona (RF-019). Es una interfaz para que las pruebas de cada módulo
 * puedan comprobar qué se avisó sin tocar la base de datos.
 */
public interface Notificador {

    /** Avisa a una persona. No hace nada si ella apagó el canal APP. */
    void aUsuario(Long usuarioId, TipoNotificacion tipo, String titulo, String mensaje, String enlaceInterno);

    /** Avisa a los técnicos con cuenta aprobada. */
    void aTecnicos(TipoNotificacion tipo, String titulo, String mensaje, String enlaceInterno);

    /** Avisa a todos los clientes con cuenta activa. */
    void aClientes(TipoNotificacion tipo, String titulo, String mensaje, String enlaceInterno);
}
