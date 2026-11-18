package com.repairsystem.api.presentation;

import com.repairsystem.api.presentation.dto.DispositivoDtos.DispositivoRequest;
import com.repairsystem.api.presentation.dto.DispositivoDtos.DispositivoResponse;
import com.repairsystem.api.security.AuthenticatedUser;
import com.repairsystem.api.service.DispositivoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dispositivos")
public class DispositivoController {

    private final DispositivoService servicio;

    public DispositivoController(DispositivoService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<DispositivoResponse> listar(
            @AuthenticationPrincipal AuthenticatedUser usuario,
            @RequestParam(required = false) Long clienteId) {
        return servicio.listar(usuario, clienteId);
    }

    @GetMapping("/{id}")
    public DispositivoResponse obtener(@AuthenticationPrincipal AuthenticatedUser usuario, @PathVariable Long id) {
        return servicio.obtener(usuario, id);
    }

    @PostMapping
    public ResponseEntity<DispositivoResponse> crear(
            @AuthenticationPrincipal AuthenticatedUser usuario, @Valid @RequestBody DispositivoRequest peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.crear(usuario, peticion));
    }

    @PutMapping("/{id}")
    public DispositivoResponse actualizar(
            @AuthenticationPrincipal AuthenticatedUser usuario,
            @PathVariable Long id,
            @Valid @RequestBody DispositivoRequest peticion) {
        return servicio.actualizar(usuario, id, peticion);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@AuthenticationPrincipal AuthenticatedUser usuario, @PathVariable Long id) {
        servicio.eliminar(usuario, id);
        return ResponseEntity.noContent().build();
    }
}
