package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.repairsystem.api.domain.TipoArchivo;
import com.repairsystem.api.presentation.error.ApiException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

class FileStorageServiceTest {

    private static final byte[] PDF = {'%', 'P', 'D', 'F', '-', '1', '.', '7'};
    private static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16};

    /** Almacén en memoria: demuestra que el servicio no depende de dónde se guardan los bytes. */
    private static final class EnMemoria implements AlmacenArchivos {
        final Map<String, byte[]> archivos = new HashMap<>();

        @Override public void guardar(String ruta, byte[] contenido) { archivos.put(ruta, contenido); }
        @Override public Optional<byte[]> leer(String ruta) { return Optional.ofNullable(archivos.get(ruta)); }
    }

    private final EnMemoria almacen = new EnMemoria();
    private final FileStorageService servicio = new FileStorageService(almacen);

    private static MockMultipartFile archivo(String nombre, byte[] contenido) {
        return new MockMultipartFile("certificado", nombre, "application/octet-stream", contenido);
    }

    private static HttpStatus estadoDe(Runnable accion) {
        return assertThrows(ApiException.class, accion::run).getStatus();
    }

    @Test
    void guardaUnCertificadoPdfEnLaCarpetaDeCertificados() {
        var r = servicio.guardarCertificado(archivo("Titulo.PDF", PDF));

        assertEquals(TipoArchivo.PDF, r.tipo());
        assertEquals("Titulo.PDF", r.nombreOriginal());
        assertTrue(r.ruta().matches("certificados/[0-9a-f-]{36}\\.pdf"));
        assertTrue(almacen.archivos.containsKey(r.ruta()));
    }

    @Test
    void elCertificadoGuardadoSePuedeVolverACargar() {
        var r = servicio.guardarCertificado(archivo("titulo.jpeg", JPG));

        assertEquals(TipoArchivo.JPG, r.tipo());
        assertTrue(servicio.cargar(r.ruta()) != null);
    }

    @Test
    void rechazaUnCertificadoQueNoCoincideConSuFormato() {
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.guardarCertificado(archivo("falso.pdf", JPG))));
        assertTrue(almacen.archivos.isEmpty());
    }

    @Test
    void rechazaFormatosNoPermitidosYArchivosVaciosOGrandes() {
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.guardarCertificado(archivo("a.exe", PDF))));
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.guardarCertificado(archivo("a.pdf", new byte[0]))));
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.guardarCertificado(null)));
        byte[] grande = new byte[5 * 1024 * 1024 + 1];
        System.arraycopy(PDF, 0, grande, 0, PDF.length);
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.guardarCertificado(archivo("grande.pdf", grande))));
        assertTrue(almacen.archivos.isEmpty());
    }

    @Test
    void cargarUnaRutaQueNoExisteDa404() {
        assertEquals(HttpStatus.NOT_FOUND, estadoDe(() -> servicio.cargar("certificados/no-existe.pdf")));
    }
}
