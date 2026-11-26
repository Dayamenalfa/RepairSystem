package com.repairsystem.api.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Optional;

/** Guarda los archivos en una carpeta del disco. Sirve para desarrollo: el disco de un servidor gratuito se borra. */
public class AlmacenDisco implements AlmacenArchivos {

    private final Path raiz;

    public AlmacenDisco(String directorio) {
        this.raiz = Paths.get(directorio).toAbsolutePath().normalize();
    }

    @Override
    public void guardar(String ruta, byte[] contenido) throws IOException {
        Path destino = raiz.resolve(ruta).normalize();
        if (!destino.startsWith(raiz)) {
            throw new IOException("Ruta fuera de la carpeta de archivos");
        }
        Files.createDirectories(destino.getParent());
        Files.write(destino, contenido, StandardOpenOption.CREATE_NEW);
    }

    @Override
    public Optional<byte[]> leer(String ruta) {
        Path origen = raiz.resolve(ruta).normalize();
        if (!origen.startsWith(raiz) || !Files.isReadable(origen) || Files.isDirectory(origen)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Files.readAllBytes(origen));
        } catch (IOException e) {
            return Optional.empty();
        }
    }
}
