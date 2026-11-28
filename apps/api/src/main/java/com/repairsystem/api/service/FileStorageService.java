package com.repairsystem.api.service;

import com.repairsystem.api.domain.TipoArchivo;
import com.repairsystem.api.presentation.error.ApiException;
import java.io.IOException;
import java.util.Locale;
import java.util.UUID;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

/**
 * Valida y guarda los archivos que suben las personas (certificados y fotos). Los bytes los guarda un
 * {@link AlmacenArchivos}: disco en desarrollo y base de datos en producción.
 */
@Service
public class FileStorageService {

    private static final long MAX_BYTES_CERTIFICADO = 5L * 1024 * 1024;
    private static final long MAX_BYTES_FOTO = 8L * 1024 * 1024;

    public record ArchivoGuardado(String nombreOriginal, TipoArchivo tipo, String ruta) {
    }

    private final AlmacenArchivos almacen;

    public FileStorageService(AlmacenArchivos almacen) {
        this.almacen = almacen;
    }

    public ArchivoGuardado guardarCertificado(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Debes adjuntar el certificado");
        }
        if (archivo.getSize() > MAX_BYTES_CERTIFICADO) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El certificado supera el tamaño máximo (5 MB)");
        }
        String original = nombreOriginal(archivo, "certificado");
        String extension = extension(original);
        TipoArchivo tipo = switch (extension) {
            case "pdf" -> TipoArchivo.PDF;
            case "jpg", "jpeg" -> TipoArchivo.JPG;
            case "png" -> TipoArchivo.PNG;
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Formato no permitido. Usa PDF, JPG o PNG");
        };
        return guardar(archivo, original, tipo, "certificados/" + UUID.randomUUID() + "." + extension,
                "El contenido del archivo no coincide con su formato", "No se pudo guardar el archivo");
    }

    /** Guarda la foto de una orden con un nombre aleatorio. Solo JPG y PNG, máximo 8 MB. */
    public ArchivoGuardado guardarFoto(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Debes adjuntar la foto");
        }
        if (archivo.getSize() > MAX_BYTES_FOTO) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La foto supera el tamaño máximo (8 MB)");
        }
        String original = nombreOriginal(archivo, "foto");
        TipoArchivo tipo = switch (extension(original)) {
            case "jpg", "jpeg" -> TipoArchivo.JPG;
            case "png" -> TipoArchivo.PNG;
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Formato no permitido. Usa JPG o PNG");
        };
        String nombre = UUID.randomUUID() + (tipo == TipoArchivo.PNG ? ".png" : ".jpg");
        return guardar(archivo, original, tipo, "fotos/" + nombre,
                "El contenido del archivo no es una imagen válida", "No se pudo guardar la foto");
    }

    public Resource cargar(String ruta) {
        return almacen.leer(ruta)
                .<Resource>map(ByteArrayResource::new)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Archivo no encontrado"));
    }

    private ArchivoGuardado guardar(
            MultipartFile archivo, String original, TipoArchivo tipo, String ruta, String errorContenido,
            String errorGuardado) {
        try {
            byte[] contenido = archivo.getBytes();
            if (!firmaValida(tipo, contenido)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, errorContenido);
            }
            almacen.guardar(ruta, contenido);
            return new ArchivoGuardado(original, tipo, ruta);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, errorGuardado);
        }
    }

    private static String nombreOriginal(MultipartFile archivo, String porDefecto) {
        return StringUtils.cleanPath(archivo.getOriginalFilename() == null ? porDefecto : archivo.getOriginalFilename());
    }

    private static String extension(String nombre) {
        int punto = nombre.lastIndexOf('.');
        return punto < 0 ? "" : nombre.substring(punto + 1).toLowerCase(Locale.ROOT);
    }

    private static boolean firmaValida(TipoArchivo tipo, byte[] b) {
        return switch (tipo) {
            case PDF -> b.length >= 4 && b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F';
            case JPG -> b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
            case PNG -> b.length >= 4 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
        };
    }
}
