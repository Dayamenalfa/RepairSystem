package com.repairsystem.api.presentation;

import com.repairsystem.api.domain.EstadoDomicilio;
import com.repairsystem.api.presentation.dto.DomicilioDtos.CambiarEstadoDomicilioRequest;
import com.repairsystem.api.presentation.dto.DomicilioDtos.CrearDomicilioRequest;
import com.repairsystem.api.presentation.dto.DomicilioDtos.DomicilioResponse;
import com.repairsystem.api.presentation.dto.PageResponse;
import com.repairsystem.api.security.AuthenticatedUser;
import com.repairsystem.api.service.DomicilioService;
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

@RestController
@RequestMapping("/api/domicilios")
public class DomicilioController {

    private final DomicilioService servicio;

    public DomicilioController(DomicilioService servicio) {
        this.servicio = servicio;
    }

    @PostMapping
    public ResponseEntity<DomicilioResponse> crear(
            @AuthenticationPrincipal AuthenticatedUser usuario, @Valid @RequestBody CrearDomicilioRequest peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.crear(usuario, peticion));
    }

    @GetMapping
    public PageResponse<DomicilioResponse> listar(
            @AuthenticationPrincipal AuthenticatedUser usuario,
            @RequestParam(required = false) EstadoDomicilio estado,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return servicio.listar(usuario, estado, page, size);
    }

    @PatchMapping("/{id}/estado")
    public DomicilioResponse cambiarEstado(
            @AuthenticationPrincipal AuthenticatedUser usuario,
            @PathVariable Long id,
            @Valid @RequestBody CambiarEstadoDomicilioRequest peticion) {
        return servicio.cambiarEstado(usuario, id, peticion);
    }
}
