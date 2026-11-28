package com.repairsystem.api.presentation;

import com.repairsystem.api.presentation.dto.NoticiaDtos.NoticiaRequest;
import com.repairsystem.api.presentation.dto.NoticiaDtos.NoticiaResponse;
import com.repairsystem.api.security.AuthenticatedUser;
import com.repairsystem.api.service.NoticiaService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NoticiaController {

    private final NoticiaService servicio;

    public NoticiaController(NoticiaService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/api/noticias")
    public List<NoticiaResponse> listar(@AuthenticationPrincipal AuthenticatedUser usuario) {
        return servicio.listar(usuario);
    }

    @PostMapping("/api/noticias")
    public ResponseEntity<NoticiaResponse> crear(
            @AuthenticationPrincipal AuthenticatedUser usuario, @Valid @RequestBody NoticiaRequest peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.crear(usuario, peticion));
    }

    @PutMapping("/api/noticias/{id}")
    public NoticiaResponse actualizar(@PathVariable Long id, @Valid @RequestBody NoticiaRequest peticion) {
        return servicio.actualizar(id, peticion);
    }

    @PatchMapping("/api/noticias/vistas")
    public ResponseEntity<Void> marcarTodasVistas(@AuthenticationPrincipal AuthenticatedUser usuario) {
        servicio.marcarTodasVistas(usuario);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/api/noticias/{id}/vista")
    public ResponseEntity<Void> marcarVista(@AuthenticationPrincipal AuthenticatedUser usuario, @PathVariable Long id) {
        servicio.marcarVista(usuario, id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/api/noticias/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        servicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
