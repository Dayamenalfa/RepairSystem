package com.repairsystem.api.presentation;

import com.repairsystem.api.presentation.dto.MaterialDtos.CompraRequest;
import com.repairsystem.api.presentation.dto.MaterialDtos.CompraResponse;
import com.repairsystem.api.presentation.dto.MaterialDtos.MaterialRequest;
import com.repairsystem.api.presentation.dto.MaterialDtos.MaterialResponse;
import com.repairsystem.api.presentation.dto.PageResponse;
import com.repairsystem.api.security.AuthenticatedUser;
import com.repairsystem.api.service.MaterialService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Solo el rol TECNICO llega aquí (regla en SecurityConfig). */
@RestController
@RequestMapping("/api/materiales")
public class MaterialController {

    private final MaterialService servicio;

    public MaterialController(MaterialService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public PageResponse<MaterialResponse> listar(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return servicio.listar(q, page, size);
    }

    @GetMapping("/alertas")
    public List<MaterialResponse> alertas() {
        return servicio.alertas();
    }

    @GetMapping("/{id}")
    public MaterialResponse obtener(@PathVariable Long id) {
        return servicio.obtener(id);
    }

    @PostMapping
    public ResponseEntity<MaterialResponse> crear(
            @AuthenticationPrincipal AuthenticatedUser usuario, @Valid @RequestBody MaterialRequest peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.crear(usuario, peticion));
    }

    @PutMapping("/{id}")
    public MaterialResponse actualizar(@PathVariable Long id, @Valid @RequestBody MaterialRequest peticion) {
        return servicio.actualizar(id, peticion);
    }

    @PostMapping("/{id}/compras")
    public ResponseEntity<CompraResponse> comprar(@PathVariable Long id, @Valid @RequestBody CompraRequest peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.registrarCompra(id, peticion));
    }
}
