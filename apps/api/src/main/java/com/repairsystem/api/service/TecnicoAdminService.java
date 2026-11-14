package com.repairsystem.api.service;

import com.repairsystem.api.domain.CertificadoTecnico;
import com.repairsystem.api.domain.EstadoUsuario;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.Verificacion;
import com.repairsystem.api.presentation.dto.AdminDtos.TecnicoAdminResponse;
import com.repairsystem.api.presentation.dto.AdminDtos.VerificacionRequest;
import com.repairsystem.api.presentation.dto.PageResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.CertificadoTecnicoRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.repository.UsuarioRepository;
import java.time.Instant;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Verificación de técnicos por parte del administrador (RF-003). */
@Service
public class TecnicoAdminService {

    private final TecnicoRepository tecnicos;
    private final CertificadoTecnicoRepository certificados;
    private final UsuarioRepository usuarios;
    private final FileStorageService almacenamiento;

    public TecnicoAdminService(
            TecnicoRepository tecnicos,
            CertificadoTecnicoRepository certificados,
            UsuarioRepository usuarios,
            FileStorageService almacenamiento) {
        this.tecnicos = tecnicos;
        this.certificados = certificados;
        this.usuarios = usuarios;
        this.almacenamiento = almacenamiento;
    }

    @Transactional(readOnly = true)
    public PageResponse<TecnicoAdminResponse> listar(Verificacion filtro, int page, int size) {
        var paginacion = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("id").descending());
        Page<Tecnico> resultado = filtro == null
                ? tecnicos.findAll(paginacion)
                : tecnicos.findByVerificacion(filtro, paginacion);
        return PageResponse.de(resultado, this::aRespuesta);
    }

    @Transactional
    public TecnicoAdminResponse decidir(Long id, VerificacionRequest peticion, Long adminId) {
        Tecnico tecnico = buscar(id);
        Verificacion decision = peticion.decision();
        if (decision == Verificacion.PENDIENTE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La decisión debe ser APROBADO o RECHAZADO");
        }
        if (decision == Verificacion.RECHAZADO && (peticion.motivo() == null || peticion.motivo().isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Debes indicar el motivo del rechazo");
        }
        tecnico.setVerificacion(decision);
        tecnico.setMotivoRechazo(decision == Verificacion.RECHAZADO ? peticion.motivo().trim() : null);
        tecnico.setVerificadoPor(usuarios.getReferenceById(adminId));
        tecnico.setFechaVerificacion(Instant.now());
        tecnico.getUsuario().setEstado(decision == Verificacion.APROBADO ? EstadoUsuario.ACTIVO : EstadoUsuario.RECHAZADO);
        return aRespuesta(tecnico);
    }

    @Transactional(readOnly = true)
    public CertificadoTecnico ultimoCertificado(Long tecnicoId) {
        buscar(tecnicoId);
        return certificados.findFirstByTecnicoIdOrderByFechaCargaDesc(tecnicoId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "El técnico no tiene certificado"));
    }

    public Resource archivo(CertificadoTecnico certificado) {
        return almacenamiento.cargar(certificado.getRuta());
    }

    private Tecnico buscar(Long id) {
        return tecnicos.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Técnico no encontrado"));
    }

    private TecnicoAdminResponse aRespuesta(Tecnico t) {
        var certificado = certificados.findFirstByTecnicoIdOrderByFechaCargaDesc(t.getId());
        return new TecnicoAdminResponse(
                t.getId(),
                t.getUsuario().getNombres(),
                t.getUsuario().getApellidos(),
                t.getUsuario().getEmail(),
                t.getNombreTaller(),
                t.getVerificacion(),
                t.getMotivoRechazo(),
                "/api/admin/tecnicos/" + t.getId() + "/certificado",
                certificado.map(CertificadoTecnico::getFechaCarga).orElse(null));
    }
}
