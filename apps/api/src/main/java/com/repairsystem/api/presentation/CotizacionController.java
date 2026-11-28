package com.repairsystem.api.presentation;

import com.repairsystem.api.domain.EstadoCotizacion;
import com.repairsystem.api.presentation.dto.CotizacionDtos.AjustarCotizacionRequest;
import com.repairsystem.api.presentation.dto.CotizacionDtos.CotizacionResponse;
import com.repairsystem.api.presentation.dto.CotizacionDtos.CrearCotizacionRequest;
import com.repairsystem.api.presentation.dto.CotizacionDtos.RespuestaCotizacionRequest;
import com.repairsystem.api.presentation.dto.PageResponse;
import com.repairsystem.api.security.AuthenticatedUser;
import com.repairsystem.api.service.CotizacionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * POST y /respuesta: cliente. PATCH del técnico: ajuste manual. GET: cliente (solo las suyas) y técnico.
 * Las reglas por rol están en SecurityConfig.
 */
@RestController
@RequestMapping("/api/cotizaciones")
public class CotizacionController {

    private final CotizacionService servicio;

    public CotizacionController(CotizacionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public PageResponse<CotizacionResponse> listar(
            @AuthenticationPrincipal AuthenticatedUser usuario,
            @RequestParam(required = false) EstadoCotizacion estado,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return servicio.listar(usuario, estado, page, size);
    }

    @GetMapping("/{id}")
    public CotizacionResponse obtener(@AuthenticationPrincipal AuthenticatedUser usuario, @PathVariable Long id) {
        return servicio.obtener(usuario, id);
    }

    @PostMapping
    public ResponseEntity<CotizacionResponse> crear(
            @AuthenticationPrincipal AuthenticatedUser usuario, @Valid @RequestBody CrearCotizacionRequest peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.crear(usuario, peticion));
    }

    @PatchMapping("/{id}")
    public CotizacionResponse ajustar(@PathVariable Long id, @Valid @RequestBody AjustarCotizacionRequest peticion) {
        return servicio.ajustar(id, peticion);
    }

    @PatchMapping("/{id}/respuesta")
    public CotizacionResponse responder(
            @AuthenticationPrincipal AuthenticatedUser usuario,
            @PathVariable Long id,
            @Valid @RequestBody RespuestaCotizacionRequest peticion) {
        return servicio.responder(usuario, id, peticion);
    }
}
