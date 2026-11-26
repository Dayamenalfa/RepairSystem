package com.repairsystem.api.presentation;

import com.repairsystem.api.presentation.dto.ServicioDtos.OpcionesCatalogoResponse;
import com.repairsystem.api.presentation.dto.ServicioDtos.ServicioRequest;
import com.repairsystem.api.presentation.dto.ServicioDtos.ServicioResponse;
import com.repairsystem.api.security.AuthenticatedUser;
import com.repairsystem.api.service.ServicioCatalogoService;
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

/** Catálogo de servicios (técnico) y opciones para el formulario de cotización (cliente y técnico). */
@RestController
@RequestMapping("/api")
public class ServicioController {

    private final ServicioCatalogoService servicio;

    public ServicioController(ServicioCatalogoService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/servicios")
    public List<ServicioResponse> listar(@RequestParam(defaultValue = "false") boolean incluirInactivos) {
        return servicio.listar(incluirInactivos);
    }

    @PostMapping("/servicios")
    public ResponseEntity<ServicioResponse> crear(
            @AuthenticationPrincipal AuthenticatedUser usuario, @Valid @RequestBody ServicioRequest peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.crear(usuario, peticion));
    }

    @PutMapping("/servicios/{id}")
    public ServicioResponse actualizar(@PathVariable Long id, @Valid @RequestBody ServicioRequest peticion) {
        return servicio.actualizar(id, peticion);
    }

    @DeleteMapping("/servicios/{id}")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        servicio.desactivar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/catalogo/opciones")
    public OpcionesCatalogoResponse opciones() {
        return servicio.opciones();
    }
}
