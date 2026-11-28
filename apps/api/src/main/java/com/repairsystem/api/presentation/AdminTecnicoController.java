package com.repairsystem.api.presentation;

import com.repairsystem.api.domain.CertificadoTecnico;
import com.repairsystem.api.domain.Verificacion;
import com.repairsystem.api.presentation.dto.AdminDtos.TecnicoAdminResponse;
import com.repairsystem.api.presentation.dto.AdminDtos.VerificacionRequest;
import com.repairsystem.api.presentation.dto.PageResponse;
import com.repairsystem.api.security.AuthenticatedUser;
import com.repairsystem.api.service.TecnicoAdminService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Solo el rol ADMIN llega aquí (regla en SecurityConfig). */
@RestController
@RequestMapping("/api/admin/tecnicos")
public class AdminTecnicoController {

    private final TecnicoAdminService servicio;

    public AdminTecnicoController(TecnicoAdminService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public PageResponse<TecnicoAdminResponse> listar(
            @RequestParam(required = false) Verificacion verificacion,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return servicio.listar(verificacion, page, size);
    }

    @PatchMapping("/{id}/verificacion")
    public TecnicoAdminResponse decidir(
            @PathVariable Long id,
            @Valid @RequestBody VerificacionRequest peticion,
            @AuthenticationPrincipal AuthenticatedUser admin) {
        return servicio.decidir(id, peticion, admin.id());
    }

    @GetMapping("/{id}/certificado")
    public ResponseEntity<Resource> certificado(@PathVariable Long id) {
        CertificadoTecnico cert = servicio.ultimoCertificado(id);
        MediaType tipo = switch (cert.getTipoArchivo()) {
            case PDF -> MediaType.APPLICATION_PDF;
            case JPG -> MediaType.IMAGE_JPEG;
            case PNG -> MediaType.IMAGE_PNG;
        };
        return ResponseEntity.ok()
                .contentType(tipo)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(cert.getNombreArchivo()).build().toString())
                .body(servicio.archivo(cert));
    }
}
