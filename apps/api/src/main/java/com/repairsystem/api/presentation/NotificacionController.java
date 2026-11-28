package com.repairsystem.api.presentation;

import com.repairsystem.api.presentation.dto.NotificacionDtos.NotificacionResponse;
import com.repairsystem.api.presentation.dto.NotificacionDtos.PreferenciaRequest;
import com.repairsystem.api.presentation.dto.NotificacionDtos.PreferenciaResponse;
import com.repairsystem.api.presentation.dto.PageResponse;
import com.repairsystem.api.security.AuthenticatedUser;
import com.repairsystem.api.service.NotificacionService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NotificacionController {

    private final NotificacionService servicio;

    public NotificacionController(NotificacionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/api/notificaciones")
    public PageResponse<NotificacionResponse> listar(
            @AuthenticationPrincipal AuthenticatedUser usuario,
            @RequestParam(defaultValue = "false") boolean soloNoLeidas,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return servicio.listar(usuario, soloNoLeidas, page, size);
    }

    @PatchMapping("/api/notificaciones/{id}/leida")
    public NotificacionResponse marcarLeida(@AuthenticationPrincipal AuthenticatedUser usuario, @PathVariable Long id) {
        return servicio.marcarLeida(usuario, id);
    }

    @PatchMapping("/api/notificaciones/leidas")
    public ResponseEntity<Void> marcarTodasLeidas(@AuthenticationPrincipal AuthenticatedUser usuario) {
        servicio.marcarTodasLeidas(usuario);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/notificaciones/preferencias")
    public List<PreferenciaResponse> preferencias(@AuthenticationPrincipal AuthenticatedUser usuario) {
        return servicio.preferencias(usuario);
    }

    @PutMapping("/api/notificaciones/preferencias")
    public List<PreferenciaResponse> guardarPreferencias(
            @AuthenticationPrincipal AuthenticatedUser usuario, @RequestBody List<PreferenciaRequest> cambios) {
        return servicio.guardarPreferencias(usuario, cambios);
    }
}
