package com.repairsystem.api.service;

import com.repairsystem.api.domain.FotoOrden;
import com.repairsystem.api.domain.MomentoFoto;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.presentation.dto.OrdenDtos.FotoResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.FotoOrdenRepository;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Fotos del estado del equipo al recibirlo, durante la reparación y al entregarlo (RF-006). */
@Service
public class FotoOrdenService {

    static final int MAX_FOTOS_POR_ORDEN = 12;
    static final int MAX_DESCRIPCION = 200;
    static final String PREFIJO_URL = "/api/archivos/";

    private final OrdenReparacionRepository ordenes;
    private final FotoOrdenRepository fotos;
    private final FileStorageService almacenamiento;

    public FotoOrdenService(
            OrdenReparacionRepository ordenes, FotoOrdenRepository fotos, FileStorageService almacenamiento) {
        this.ordenes = ordenes;
        this.fotos = fotos;
        this.almacenamiento = almacenamiento;
    }

    @Transactional
    public FotoResponse subir(Long ordenId, MultipartFile archivo, MomentoFoto momento, String descripcion) {
        OrdenReparacion orden = ordenes.findById(ordenId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Orden no encontrada"));
        if (momento == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Indica el momento de la foto");
        }
        String nota = descripcion == null || descripcion.isBlank() ? null : descripcion.trim();
        if (nota != null && nota.length() > MAX_DESCRIPCION) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "La descripción admite máximo " + MAX_DESCRIPCION + " caracteres");
        }
        if (fotos.countByOrdenId(ordenId) >= MAX_FOTOS_POR_ORDEN) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Una orden admite máximo " + MAX_FOTOS_POR_ORDEN + " fotos");
        }
        var guardado = almacenamiento.guardarFoto(archivo);

        FotoOrden foto = new FotoOrden();
        foto.setOrden(orden);
        foto.setRuta(guardado.ruta());
        foto.setMomento(momento);
        foto.setDescripcion(nota);
        return aRespuesta(fotos.save(foto));
    }

    public static FotoResponse aRespuesta(FotoOrden f) {
        return new FotoResponse(f.getId(), PREFIJO_URL + f.getRuta(), f.getMomento().name(), f.getDescripcion());
    }
}
