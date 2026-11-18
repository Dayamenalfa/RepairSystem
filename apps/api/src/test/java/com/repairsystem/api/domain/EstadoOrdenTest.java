package com.repairsystem.api.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class EstadoOrdenTest {

    @Test
    void siguePorElFlujoNormalHastaLaEntrega() {
        assertTrue(EstadoOrden.RECIBIDO.puedePasarA(EstadoOrden.EN_DIAGNOSTICO));
        assertTrue(EstadoOrden.EN_DIAGNOSTICO.puedePasarA(EstadoOrden.ESPERANDO_APROBACION));
        assertTrue(EstadoOrden.ESPERANDO_APROBACION.puedePasarA(EstadoOrden.EN_REPARACION));
        assertTrue(EstadoOrden.EN_REPARACION.puedePasarA(EstadoOrden.REPARADO));
        assertTrue(EstadoOrden.REPARADO.puedePasarA(EstadoOrden.ENTREGADO));
    }

    @Test
    void noPermiteSaltarseElProcesoNiRetroceder() {
        assertFalse(EstadoOrden.RECIBIDO.puedePasarA(EstadoOrden.REPARADO));
        assertFalse(EstadoOrden.RECIBIDO.puedePasarA(EstadoOrden.ENTREGADO));
        assertFalse(EstadoOrden.EN_REPARACION.puedePasarA(EstadoOrden.RECIBIDO));
        assertFalse(EstadoOrden.REPARADO.puedePasarA(EstadoOrden.EN_REPARACION));
    }

    @Test
    void sePuedeCancelarAntesDeLaEntrega() {
        for (EstadoOrden e : List.of(EstadoOrden.RECIBIDO, EstadoOrden.EN_DIAGNOSTICO,
                EstadoOrden.ESPERANDO_APROBACION, EstadoOrden.EN_REPARACION, EstadoOrden.REPARADO)) {
            assertTrue(e.puedePasarA(EstadoOrden.CANCELADO), e + " debería poder cancelarse");
        }
    }

    @Test
    void entregadoYCanceladoSonFinales() {
        assertTrue(EstadoOrden.ENTREGADO.siguientes().isEmpty());
        assertTrue(EstadoOrden.CANCELADO.siguientes().isEmpty());
    }

    @Test
    void agrupaLosEstadosComoPideElContrato() {
        assertEquals(GrupoEstado.NO_INICIADA, EstadoOrden.RECIBIDO.getGrupo());
        assertEquals(GrupoEstado.EN_PROCESO, EstadoOrden.EN_REPARACION.getGrupo());
        assertEquals(GrupoEstado.TERMINADA, EstadoOrden.ENTREGADO.getGrupo());
        assertEquals(GrupoEstado.CANCELADA, EstadoOrden.CANCELADO.getGrupo());
        assertEquals(List.of(EstadoOrden.EN_DIAGNOSTICO, EstadoOrden.ESPERANDO_APROBACION, EstadoOrden.EN_REPARACION),
                EstadoOrden.delGrupo(GrupoEstado.EN_PROCESO));
    }

    @Test
    void elProgresoAumentaConElFlujoYTerminaEn100() {
        assertEquals(100, EstadoOrden.ENTREGADO.getProgreso());
        assertEquals(0, EstadoOrden.CANCELADO.getProgreso());
        assertTrue(EstadoOrden.EN_REPARACION.getProgreso() > EstadoOrden.EN_DIAGNOSTICO.getProgreso());
    }
}
