package com.repairsystem.api.presentation;

import com.repairsystem.api.presentation.dto.PagoDtos.PagoRequest;
import com.repairsystem.api.presentation.dto.PagoDtos.PagosResponse;
import com.repairsystem.api.security.AuthenticatedUser;
import com.repairsystem.api.service.PagoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ordenes/{ordenId}/pagos")
public class PagoController {

    private final PagoService servicio;

    public PagoController(PagoService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public PagosResponse resumen(@AuthenticationPrincipal AuthenticatedUser usuario, @PathVariable Long ordenId) {
        return servicio.resumen(usuario, ordenId);
    }

    @PostMapping
    public ResponseEntity<PagosResponse> registrar(@PathVariable Long ordenId, @Valid @RequestBody PagoRequest peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.registrar(ordenId, peticion));
    }
}
