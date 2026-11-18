package com.repairsystem.api.domain;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Estados de una orden de reparación, con su grupo, su progreso y las transiciones permitidas. */
public enum EstadoOrden {
    RECIBIDO(GrupoEstado.NO_INICIADA, 10),
    EN_DIAGNOSTICO(GrupoEstado.EN_PROCESO, 25),
    ESPERANDO_APROBACION(GrupoEstado.EN_PROCESO, 40),
    EN_REPARACION(GrupoEstado.EN_PROCESO, 65),
    REPARADO(GrupoEstado.TERMINADA, 90),
    ENTREGADO(GrupoEstado.TERMINADA, 100),
    CANCELADO(GrupoEstado.CANCELADA, 0);

    private final GrupoEstado grupo;
    private final int progreso;

    EstadoOrden(GrupoEstado grupo, int progreso) {
        this.grupo = grupo;
        this.progreso = progreso;
    }

    public GrupoEstado getGrupo() { return grupo; }

    public int getProgreso() { return progreso; }

    /** Estados a los que se puede pasar desde este. ENTREGADO y CANCELADO son finales. */
    public Set<EstadoOrden> siguientes() {
        return switch (this) {
            case RECIBIDO -> EnumSet.of(EN_DIAGNOSTICO, CANCELADO);
            case EN_DIAGNOSTICO -> EnumSet.of(ESPERANDO_APROBACION, EN_REPARACION, CANCELADO);
            case ESPERANDO_APROBACION -> EnumSet.of(EN_REPARACION, CANCELADO);
            case EN_REPARACION -> EnumSet.of(REPARADO, CANCELADO);
            case REPARADO -> EnumSet.of(ENTREGADO, CANCELADO);
            case ENTREGADO, CANCELADO -> EnumSet.noneOf(EstadoOrden.class);
        };
    }

    public boolean puedePasarA(EstadoOrden destino) {
        return siguientes().contains(destino);
    }

    public static List<EstadoOrden> delGrupo(GrupoEstado grupo) {
        return Arrays.stream(values()).filter(e -> e.grupo == grupo).toList();
    }
}
