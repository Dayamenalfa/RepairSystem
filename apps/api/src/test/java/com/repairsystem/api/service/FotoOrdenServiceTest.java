package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.FotoOrden;
import com.repairsystem.api.domain.MomentoFoto;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.Prioridad;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.FotoOrdenRepository;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

class FotoOrdenServiceTest {

    private static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F'};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0};

    private final OrdenReparacionRepository ordenes = mock(OrdenReparacionRepository.class);
    private final FotoOrdenRepository fotos = mock(FotoOrdenRepository.class);
    private final Path carpeta = carpetaTemporal();
    private final FileStorageService almacenamiento = new FileStorageService(new AlmacenDisco(carpeta.toString()));
    private final FotoOrdenService servicio = new FotoOrdenService(ordenes, fotos, almacenamiento);
    private final List<FotoOrden> guardadas = new ArrayList<>();
    private long enLaOrden = 0;

    FotoOrdenServiceTest() {
        OrdenReparacion o = TestDatos.orden(7, TestDatos.cliente(5L, 10L), EstadoOrden.RECIBIDO, Prioridad.NORMAL, "2");
        when(ordenes.findById(7L)).thenReturn(Optional.of(o));
        when(fotos.countByOrdenId(anyLong())).thenAnswer(i -> enLaOrden + guardadas.size());
        when(fotos.save(any(FotoOrden.class))).thenAnswer(i -> {
            FotoOrden f = i.getArgument(0);
            f.setId(100L + guardadas.size());
            guardadas.add(f);
            return f;
        });
    }

    private static Path carpetaTemporal() {
        try {
            return Files.createTempDirectory("repairsystem-fotos");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static MockMultipartFile archivo(String nombre, byte[] contenido) {
        return new MockMultipartFile("archivo", nombre, "image/jpeg", contenido);
    }

    private long archivosGuardados() {
        Path fotosDir = carpeta.resolve("fotos");
        if (!Files.exists(fotosDir)) {
            return 0;
        }
        try (Stream<Path> s = Files.list(fotosDir)) {
            return s.count();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static HttpStatus estadoDe(Runnable accion) {
        return assertThrows(ApiException.class, accion::run).getStatus();
    }

    @Test
    void guardaUnaFotoJpgYResponde() {
        var r = servicio.subir(7L, archivo("Pantalla.JPG", JPG), MomentoFoto.RECEPCION, "  Pantalla rota  ");

        assertEquals("RECEPCION", r.momento());
        assertEquals("Pantalla rota", r.descripcion());
        assertTrue(r.url().startsWith("/api/archivos/fotos/"));
        assertTrue(r.url().endsWith(".jpg"));
        assertEquals(1, archivosGuardados());
        FotoOrden f = guardadas.get(0);
        assertTrue(f.getRuta().startsWith("fotos/"));
        assertEquals(7L, f.getOrden().getId());
        // El archivo guardado existe y se puede volver a cargar.
        assertTrue(Files.exists(carpeta.resolve(f.getRuta())));
        assertTrue(almacenamiento.cargar(f.getRuta()) != null);
    }

    @Test
    void guardaUnaFotoPngConExtensionPng() {
        var r = servicio.subir(7L, archivo("equipo.png", PNG), MomentoFoto.PROCESO, null);

        assertTrue(r.url().endsWith(".png"));
        assertNull(r.descripcion());
    }

    @Test
    void elNombreGuardadoNoDependeDelNombreOriginal() {
        var r = servicio.subir(7L, archivo("../../etc/passwd.jpg", JPG), MomentoFoto.ENTREGA, null);

        assertTrue(r.url().matches("/api/archivos/fotos/[0-9a-f-]{36}\\.jpg"));
        assertEquals(1, archivosGuardados());
    }

    @Test
    void rechazaUnArchivoCuyoContenidoNoEsUnaImagen() {
        byte[] texto = "esto no es una foto".getBytes();

        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() ->
                servicio.subir(7L, archivo("falsa.jpg", texto), MomentoFoto.RECEPCION, null)));
        assertEquals(0, archivosGuardados());
        assertTrue(guardadas.isEmpty());
    }

    @Test
    void rechazaFormatosQueNoSonJpgNiPng() {
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() ->
                servicio.subir(7L, archivo("foto.gif", JPG), MomentoFoto.RECEPCION, null)));
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() ->
                servicio.subir(7L, archivo("documento.pdf", JPG), MomentoFoto.RECEPCION, null)));
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() ->
                servicio.subir(7L, archivo("sin-extension", JPG), MomentoFoto.RECEPCION, null)));
    }

    @Test
    void rechazaUnArchivoVacioOAusente() {
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() ->
                servicio.subir(7L, archivo("foto.jpg", new byte[0]), MomentoFoto.RECEPCION, null)));
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.subir(7L, null, MomentoFoto.RECEPCION, null)));
    }

    @Test
    void rechazaUnaFotoDeMasDeOchoMegas() {
        byte[] grande = new byte[8 * 1024 * 1024 + 1];
        System.arraycopy(JPG, 0, grande, 0, JPG.length);

        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() ->
                servicio.subir(7L, archivo("grande.jpg", grande), MomentoFoto.RECEPCION, null)));
        assertEquals(0, archivosGuardados());
    }

    @Test
    void exigeElMomento() {
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.subir(7L, archivo("a.jpg", JPG), null, null)));
    }

    @Test
    void laDescripcionAdmiteDoscientosCaracteres() {
        assertEquals("a".repeat(200),
                servicio.subir(7L, archivo("a.jpg", JPG), MomentoFoto.RECEPCION, "a".repeat(200)).descripcion());
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() ->
                servicio.subir(7L, archivo("b.jpg", JPG), MomentoFoto.RECEPCION, "a".repeat(201))));
    }

    @Test
    void unaDescripcionEnBlancoSeGuardaVacia() {
        assertNull(servicio.subir(7L, archivo("a.jpg", JPG), MomentoFoto.RECEPCION, "   ").descripcion());
    }

    @Test
    void unaOrdenAdmiteDoceFotosComoMaximo() {
        enLaOrden = FotoOrdenService.MAX_FOTOS_POR_ORDEN;

        assertEquals(HttpStatus.CONFLICT, estadoDe(() ->
                servicio.subir(7L, archivo("a.jpg", JPG), MomentoFoto.RECEPCION, null)));
        assertEquals(0, archivosGuardados());
    }

    @Test
    void conUnaOrdenQueNoExisteDa404() {
        assertEquals(HttpStatus.NOT_FOUND, estadoDe(() ->
                servicio.subir(99L, archivo("a.jpg", JPG), MomentoFoto.RECEPCION, null)));
    }

    @Test
    void noSeSirvenArchivosFueraDeLaCarpeta() {
        assertEquals(HttpStatus.NOT_FOUND, estadoDe(() -> almacenamiento.cargar("../fuera.txt")));
        assertEquals(HttpStatus.NOT_FOUND, estadoDe(() -> almacenamiento.cargar("fotos/no-existe.jpg")));
    }
}
