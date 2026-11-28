package com.repairsystem.api.presentation;

import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.GrupoEstado;
import com.repairsystem.api.domain.Prioridad;
import com.repairsystem.api.presentation.dto.OrdenDtos.AjustarCostosRequest;
import com.repairsystem.api.presentation.dto.OrdenDtos.CambiarEstadoRequest;
import com.repairsystem.api.presentation.dto.OrdenDtos.CambiarPrioridadRequest;
import com.repairsystem.api.presentation.dto.OrdenDtos.CrearOrdenRequest;
import com.repairsystem.api.presentation.dto.OrdenDtos.OrdenDetalleResponse;
import com.repairsystem.api.presentation.dto.OrdenDtos.OrdenResponse;
import com.repairsystem.api.presentation.dto.OrdenDtos.RespuestaOrdenRequest;
import com.repairsystem.api.presentation.dto.PageResponse;
import com.repairsystem.api.repository.OrdenFiltro;
import com.repairsystem.api.security.AuthenticatedUser;
import com.repairsystem.api.service.OrdenService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ordenes")
public class OrdenController {

    private static final ZoneId ZONA = ZoneId.of("America/Bogota");

    private final OrdenService servicio;

    public OrdenController(OrdenService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public PageResponse<OrdenResponse> listar(
            @AuthenticationPrincipal AuthenticatedUser usuario,
            @RequestParam(required = false) EstadoOrden estado,
            @RequestParam(required = false) GrupoEstado grupo,
            @RequestParam(required = false) Prioridad prioridad,
            @RequestParam(required = false) Long dispositivoId,
            @RequestParam(required = false) Long clienteId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var filtro = new OrdenFiltro(
                estado, grupo, prioridad, dispositivoId, clienteId,
                desde == null ? null : desde.atStartOfDay(ZONA).toInstant(),
                hasta == null ? null : hasta.plusDays(1).atStartOfDay(ZONA).toInstant().minusMillis(1));
        return servicio.listar(usuario, filtro, page, size);
    }

    @GetMapping("/{id}")
    public OrdenDetalleResponse detalle(@AuthenticationPrincipal AuthenticatedUser usuario, @PathVariable Long id) {
        return servicio.detalle(usuario, id);
    }

    @PostMapping
    public ResponseEntity<OrdenDetalleResponse> crear(
            @AuthenticationPrincipal AuthenticatedUser usuario, @Valid @RequestBody CrearOrdenRequest peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.crear(usuario, peticion));
    }

    @PatchMapping("/{id}/estado")
    public OrdenDetalleResponse cambiarEstado(
            @AuthenticationPrincipal AuthenticatedUser usuario,
            @PathVariable Long id,
            @Valid @RequestBody CambiarEstadoRequest peticion) {
        return servicio.cambiarEstado(usuario, id, peticion);
    }

    @PatchMapping("/{id}/prioridad")
    public OrdenResponse cambiarPrioridad(@PathVariable Long id, @Valid @RequestBody CambiarPrioridadRequest peticion) {
        return servicio.cambiarPrioridad(id, peticion);
    }

    /** Cliente: aprueba o rechaza cuando la orden está en ESPERANDO_APROBACION. */
    @PatchMapping("/{id}/respuesta")
    public OrdenDetalleResponse responder(
            @AuthenticationPrincipal AuthenticatedUser usuario,
            @PathVariable Long id,
            @Valid @RequestBody RespuestaOrdenRequest peticion) {
        return servicio.responderAprobacion(usuario, id, peticion);
    }

    /** Técnico: horas estimadas y costo de mano de obra. */
    @PatchMapping("/{id}/costos")
    public OrdenDetalleResponse ajustarCostos(@PathVariable Long id, @Valid @RequestBody AjustarCostosRequest peticion) {
        return servicio.ajustarCostos(id, peticion);
    }
}
