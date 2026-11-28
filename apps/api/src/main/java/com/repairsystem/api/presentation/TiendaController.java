package com.repairsystem.api.presentation;

import com.repairsystem.api.domain.CategoriaTienda;
import com.repairsystem.api.presentation.dto.TiendaDtos.EnlaceTiendaRequest;
import com.repairsystem.api.presentation.dto.TiendaDtos.EnlaceTiendaResponse;
import com.repairsystem.api.presentation.dto.TiendaDtos.MarcaTiendaResponse;
import com.repairsystem.api.security.AuthenticatedUser;
import com.repairsystem.api.service.TiendaService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TiendaController {

    private final TiendaService servicio;

    public TiendaController(TiendaService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/api/tienda/marcas")
    public List<MarcaTiendaResponse> marcas() {
        return servicio.marcas();
    }

    @GetMapping("/api/tienda/enlaces")
    public List<EnlaceTiendaResponse> enlaces(
            @RequestParam(required = false) String marca,
            @RequestParam(required = false) String modelo,
            @RequestParam(required = false) CategoriaTienda categoria,
            @RequestParam(required = false) String q) {
        return servicio.buscar(marca, modelo, categoria, q);
    }

    @PostMapping("/api/tienda/enlaces")
    public ResponseEntity<EnlaceTiendaResponse> crear(
            @AuthenticationPrincipal AuthenticatedUser usuario, @Valid @RequestBody EnlaceTiendaRequest peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.crear(usuario, peticion));
    }

    @PutMapping("/api/tienda/enlaces/{id}")
    public EnlaceTiendaResponse actualizar(@PathVariable Long id, @Valid @RequestBody EnlaceTiendaRequest peticion) {
        return servicio.actualizar(id, peticion);
    }

    @DeleteMapping("/api/tienda/enlaces/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        servicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
