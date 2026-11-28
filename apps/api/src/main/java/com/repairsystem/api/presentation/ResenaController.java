package com.repairsystem.api.presentation;

import com.repairsystem.api.presentation.dto.OrdenDtos.ResenaResponse;
import com.repairsystem.api.presentation.dto.ResenaDtos.CrearResenaRequest;
import com.repairsystem.api.presentation.dto.ResenaDtos.ResenasResponse;
import com.repairsystem.api.security.AuthenticatedUser;
import com.repairsystem.api.service.ResenaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ResenaController {

    private final ResenaService servicio;

    public ResenaController(ResenaService servicio) {
        this.servicio = servicio;
    }

    @PostMapping("/api/ordenes/{id}/resena")
    public ResponseEntity<ResenaResponse> crear(
            @AuthenticationPrincipal AuthenticatedUser usuario,
            @PathVariable Long id,
            @Valid @RequestBody CrearResenaRequest peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.crear(usuario, id, peticion));
    }

    @GetMapping("/api/resenas")
    public ResenasResponse listar() {
        return servicio.listar();
    }
}
