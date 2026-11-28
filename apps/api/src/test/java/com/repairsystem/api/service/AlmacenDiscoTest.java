package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class AlmacenDiscoTest {

    private final Path carpeta = carpetaTemporal();
    private final AlmacenDisco almacen = new AlmacenDisco(carpeta.toString());

    private static Path carpetaTemporal() {
        try {
            return Files.createTempDirectory("repairsystem-almacen");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void guardaYLeeLosMismosBytes() throws IOException {
        byte[] datos = {1, 2, 3, 4, 5};

        almacen.guardar("fotos/a.jpg", datos);

        assertArrayEquals(datos, almacen.leer("fotos/a.jpg").orElseThrow());
        assertTrue(Files.exists(carpeta.resolve("fotos/a.jpg")));
    }

    @Test
    void unaRutaQueNoExisteDaVacio() {
        assertTrue(almacen.leer("fotos/no-existe.jpg").isEmpty());
        assertTrue(almacen.leer("fotos").isEmpty());
    }

    @Test
    void noSeEscribeNiSeLeeFueraDeLaCarpeta() {
        assertThrows(IOException.class, () -> almacen.guardar("../fuera.txt", new byte[] {1}));
        assertTrue(almacen.leer("../fuera.txt").isEmpty());
    }

    @Test
    void noSobrescribeUnArchivoExistente() throws IOException {
        almacen.guardar("fotos/a.jpg", new byte[] {1});

        assertThrows(IOException.class, () -> almacen.guardar("fotos/a.jpg", new byte[] {2}));
        assertArrayEquals(new byte[] {1}, almacen.leer("fotos/a.jpg").orElseThrow());
    }
}
