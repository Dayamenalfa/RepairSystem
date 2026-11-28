package com.repairsystem.api.presentation;

import com.repairsystem.api.presentation.dto.MaterialDtos.UsarMaterialRequest;
import com.repairsystem.api.presentation.dto.OrdenDtos.MaterialUsadoResponse;
import com.repairsystem.api.service.OrdenMaterialService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Solo el rol TECNICO llega aquí (regla en SecurityConfig). */
@RestController
@RequestMapping("/api/ordenes/{ordenId}/materiales")
public class OrdenMaterialController {

    private final OrdenMaterialService servicio;

    public OrdenMaterialController(OrdenMaterialService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<MaterialUsadoResponse> listar(@PathVariable Long ordenId) {
        return servicio.listar(ordenId);
    }

    @PostMapping
    public ResponseEntity<MaterialUsadoResponse> agregar(
            @PathVariable Long ordenId, @Valid @RequestBody UsarMaterialRequest peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.agregar(ordenId, peticion));
    }
}
