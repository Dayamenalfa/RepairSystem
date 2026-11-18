package com.repairsystem.api.presentation;

import com.repairsystem.api.presentation.dto.OrdenDtos.SeguimientoResponse;
import com.repairsystem.api.service.OrdenService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Consulta pública (sin iniciar sesión) del estado de una reparación. */
@RestController
@RequestMapping("/api/seguimiento")
public class SeguimientoController {

    private final OrdenService servicio;

    public SeguimientoController(OrdenService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/{codigo}")
    public SeguimientoResponse consultar(@PathVariable String codigo) {
        return servicio.seguimiento(codigo);
    }
}
