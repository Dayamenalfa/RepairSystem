package com.repairsystem.api.domain;

import java.util.Set;

public enum EstadoDomicilio {
    PENDIENTE, CONFIRMADA, RECOGIDA, ENTREGADA, CANCELADA;

    /** Un domicilio activo todavía puede cancelarse o avanzar. */
    public static final Set<EstadoDomicilio> ACTIVOS = Set.of(PENDIENTE, CONFIRMADA);

    public boolean estaActivo() {
        return ACTIVOS.contains(this);
    }
}
