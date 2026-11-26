package com.repairsystem.api.presentation;

import com.repairsystem.api.presentation.dto.TallerDtos.ConfiguracionRequest;
import com.repairsystem.api.presentation.dto.TallerDtos.ConfiguracionResponse;
import com.repairsystem.api.security.AuthenticatedUser;
import com.repairsystem.api.service.ConfiguracionService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** GET: técnico y cliente (el cliente sin tarifa ni margen). PUT: solo técnico (regla en SecurityConfig). */
@RestController
@RequestMapping("/api/taller/configuracion")
public class ConfiguracionController {

    private final ConfiguracionService servicio;

    public ConfiguracionController(ConfiguracionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public ConfiguracionResponse obtener(@AuthenticationPrincipal AuthenticatedUser usuario) {
        return servicio.obtener(usuario);
    }

    @PutMapping
    public ConfiguracionResponse actualizar(
            @AuthenticationPrincipal AuthenticatedUser usuario, @Valid @RequestBody ConfiguracionRequest peticion) {
        return servicio.actualizar(usuario, peticion);
    }
}
