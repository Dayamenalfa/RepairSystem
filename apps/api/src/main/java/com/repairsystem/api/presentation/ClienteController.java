package com.repairsystem.api.presentation;

import com.repairsystem.api.presentation.dto.DispositivoDtos.ClienteResumen;
import com.repairsystem.api.presentation.dto.PageResponse;
import com.repairsystem.api.service.ClienteService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Solo el rol TECNICO llega aquí (regla en SecurityConfig). */
@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteService servicio;

    public ClienteController(ClienteService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public PageResponse<ClienteResumen> buscar(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return servicio.buscar(q, page, size);
    }
}
