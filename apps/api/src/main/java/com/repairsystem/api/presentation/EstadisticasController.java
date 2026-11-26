package com.repairsystem.api.presentation;

import com.repairsystem.api.presentation.dto.EstadisticasDtos.CargaTrabajoResponse;
import com.repairsystem.api.presentation.dto.EstadisticasDtos.FinanzasResponse;
import com.repairsystem.api.presentation.dto.EstadisticasDtos.Periodo;
import com.repairsystem.api.presentation.dto.EstadisticasDtos.ProyectosResponse;
import com.repairsystem.api.presentation.dto.EstadisticasDtos.ResumenResponse;
import com.repairsystem.api.presentation.dto.EstadisticasDtos.SatisfaccionResponse;
import com.repairsystem.api.service.EstadisticasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EstadisticasController {

    private final EstadisticasService servicio;

    public EstadisticasController(EstadisticasService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/api/estadisticas/resumen")
    public ResumenResponse resumen() {
        return servicio.resumen();
    }

    @GetMapping("/api/estadisticas/carga-trabajo")
    public CargaTrabajoResponse cargaTrabajo(@RequestParam(defaultValue = "SEMANA") Periodo periodo) {
        return servicio.cargaTrabajo(periodo);
    }

    @GetMapping("/api/estadisticas/proyectos")
    public ProyectosResponse proyectos() {
        return servicio.proyectos();
    }

    @GetMapping("/api/estadisticas/satisfaccion")
    public SatisfaccionResponse satisfaccion() {
        return servicio.satisfaccion();
    }

    @GetMapping("/api/estadisticas/finanzas")
    public FinanzasResponse finanzas(@RequestParam(defaultValue = "MES") Periodo periodo) {
        return servicio.finanzas(periodo);
    }
}
