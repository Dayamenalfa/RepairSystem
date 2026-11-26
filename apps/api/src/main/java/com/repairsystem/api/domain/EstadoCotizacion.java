package com.repairsystem.api.domain;

/** Estados de una cotización (RF-009). Los valores coinciden con el CHECK de la tabla `cotizacion`. */
public enum EstadoCotizacion {
    PENDIENTE_REVISION, COTIZADA, APROBADA, RECHAZADA, VENCIDA
}
