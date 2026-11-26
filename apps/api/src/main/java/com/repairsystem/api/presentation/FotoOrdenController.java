package com.repairsystem.api.presentation;

import com.repairsystem.api.domain.MomentoFoto;
import com.repairsystem.api.presentation.dto.OrdenDtos.FotoResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.service.FileStorageService;
import com.repairsystem.api.service.FotoOrdenService;
import java.time.Duration;
import java.util.regex.Pattern;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class FotoOrdenController {

    /** Solo se sirven los nombres que genera el servidor: un UUID y .jpg o .png. */
    private static final Pattern NOMBRE_FOTO = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(jpg|png)");

    private final FotoOrdenService fotos;
    private final FileStorageService almacenamiento;

    public FotoOrdenController(FotoOrdenService fotos, FileStorageService almacenamiento) {
        this.fotos = fotos;
        this.almacenamiento = almacenamiento;
    }

    @PostMapping(value = "/api/ordenes/{id}/fotos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FotoResponse> subir(
            @PathVariable Long id,
            @RequestParam("archivo") MultipartFile archivo,
            @RequestParam("momento") MomentoFoto momento,
            @RequestParam(value = "descripcion", required = false) String descripcion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(fotos.subir(id, archivo, momento, descripcion));
    }

    @GetMapping("/api/archivos/fotos/{nombre}")
    public ResponseEntity<Resource> foto(@PathVariable String nombre) {
        if (!NOMBRE_FOTO.matcher(nombre).matches()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Archivo no encontrado");
        }
        Resource archivo = almacenamiento.cargar("fotos/" + nombre);
        return ResponseEntity.ok()
                .contentType(nombre.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic())
                .body(archivo);
    }
}
