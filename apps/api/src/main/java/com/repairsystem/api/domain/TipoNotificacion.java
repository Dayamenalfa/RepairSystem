package com.repairsystem.api.domain;

/** Motivo de una notificación. El frontend recibe el nombre como texto. */
public enum TipoNotificacion {
    ORDEN_CREADA,
    ORDEN_ESTADO,
    ORDEN_RESPUESTA,
    COTIZACION_REVISION,
    COTIZACION_APROBADA,
    DOMICILIO_NUEVO,
    DOMICILIO_ESTADO,
    RESENA_NUEVA,
    STOCK_BAJO,
    NOTICIA,
    MENSAJE_NUEVO
}
