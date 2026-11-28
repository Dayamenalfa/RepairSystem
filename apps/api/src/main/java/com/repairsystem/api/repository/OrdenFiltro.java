package com.repairsystem.api.repository;

import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.GrupoEstado;
import com.repairsystem.api.domain.Prioridad;
import java.time.Instant;

/** Criterios opcionales para buscar órdenes. Un valor null significa "sin filtrar por ese campo". */
public record OrdenFiltro(
        EstadoOrden estado,
        GrupoEstado grupo,
        Prioridad prioridad,
        Long dispositivoId,
        Long clienteId,
        Instant desde,
        Instant hasta) {
}
