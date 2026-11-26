package com.repairsystem.api.service;

import com.repairsystem.api.domain.TipoArchivo;
import com.repairsystem.api.presentation.error.ApiException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

/** Guarda archivos en disco (carpeta configurable). En producción se reemplazará por almacenamiento en la nube. */
@Service
public class FileStorageService {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final long MAX_BYTES_FOTO = 8L * 1024 * 1024;

    public record ArchivoGuardado(String nombreOriginal, TipoArchivo tipo, String ruta) {
    }

    private final Path raiz;

    public FileStorageService(@Value("${app.storage.dir}") String directorio) {
        this.raiz = Paths.get(directorio).toAbsolutePath().normalize();
    }

    public ArchivoGuardado guardarCertificado(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Debes adjuntar el certificado");
        }
        if (archivo.getSize() > MAX_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El certificado supera el tamaño máximo (5 MB)");
        }
        String original = StringUtils.cleanPath(
                archivo.getOriginalFilename() == null ? "certificado" : archivo.getOriginalFilename());
        String extension = extension(original);
        TipoArchivo tipo = switch (extension) {
            case "pdf" -> TipoArchivo.PDF;
            case "jpg", "jpeg" -> TipoArchivo.JPG;
            case "png" -> TipoArchivo.PNG;
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Formato no permitido. Usa PDF, JPG o PNG");
        };
        try {
            byte[] cabecera;
            try (InputStream in = archivo.getInputStream()) {
                cabecera = in.readNBytes(8);
            }
            if (!firmaValida(tipo, cabecera)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "El contenido del archivo no coincide con su formato");
            }
            Path carpeta = raiz.resolve("certificados");
            Files.createDirectories(carpeta);
            String nombre = UUID.randomUUID() + "." + extension;
            try (InputStream in = archivo.getInputStream()) {
                Files.copy(in, carpeta.resolve(nombre));
            }
            return new ArchivoGuardado(original, tipo, "certificados/" + nombre);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar el archivo");
        }
    }

    /** Guarda la foto de una orden con un nombre aleatorio. Solo JPG y PNG, máximo 8 MB. */
    public ArchivoGuardado guardarFoto(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Debes adjuntar la foto");
        }
        if (archivo.getSize() > MAX_BYTES_FOTO) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La foto supera el tamaño máximo (8 MB)");
        }
        String original = StringUtils.cleanPath(archivo.getOriginalFilename() == null ? "foto" : archivo.getOriginalFilename());
        TipoArchivo tipo = switch (extension(original)) {
            case "jpg", "jpeg" -> TipoArchivo.JPG;
            case "png" -> TipoArchivo.PNG;
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Formato no permitido. Usa JPG o PNG");
        };
        try {
            byte[] cabecera;
            try (InputStream in = archivo.getInputStream()) {
                cabecera = in.readNBytes(8);
            }
            if (!firmaValida(tipo, cabecera)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "El contenido del archivo no es una imagen válida");
            }
            Path carpeta = raiz.resolve("fotos");
            Files.createDirectories(carpeta);
            String nombre = UUID.randomUUID() + (tipo == TipoArchivo.PNG ? ".png" : ".jpg");
            try (InputStream in = archivo.getInputStream()) {
                Files.copy(in, carpeta.resolve(nombre));
            }
            return new ArchivoGuardado(original, tipo, "fotos/" + nombre);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar la foto");
        }
    }

    public Resource cargar(String ruta) {
        Path destino = raiz.resolve(ruta).normalize();
        if (!destino.startsWith(raiz) || !Files.isReadable(destino)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Archivo no encontrado");
        }
        return new FileSystemResource(destino);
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
