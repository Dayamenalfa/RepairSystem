package com.repairsystem.api.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.repairsystem.api.domain.Rol;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRETO = "clave-de-prueba-con-mas-de-32-caracteres-123456";

    private final JwtService servicio = new JwtService(SECRETO, 60);

    @Test
    void generaYValidaUnToken() {
        String token = servicio.generarToken(7L, "tecnico@demo.com", Rol.TECNICO);

        var usuario = servicio.validar(token);

        assertTrue(usuario.isPresent());
        assertEquals(7L, usuario.get().id());
        assertEquals("tecnico@demo.com", usuario.get().email());
        assertEquals(Rol.TECNICO, usuario.get().rol());
    }

    @Test
    void rechazaUnTokenAlterado() {
        String token = servicio.generarToken(1L, "a@b.com", Rol.CLIENTE);

        assertTrue(servicio.validar(token + "x").isEmpty());
        assertTrue(servicio.validar("no-es-un-token").isEmpty());
    }

    @Test
    void rechazaUnTokenFirmadoConOtraClave() {
        var otro = new JwtService("otra-clave-distinta-con-mas-de-32-caracteres-999", 60);

        assertTrue(servicio.validar(otro.generarToken(1L, "a@b.com", Rol.ADMIN)).isEmpty());
    }

    @Test
    void rechazaUnTokenVencido() {
        var vencido = new JwtService(SECRETO, -1);

        assertTrue(servicio.validar(vencido.generarToken(1L, "a@b.com", Rol.CLIENTE)).isEmpty());
    }

    @Test
    void exigeUnSecretoDeAlMenos32Caracteres() {
        assertThrows(IllegalStateException.class, () -> new JwtService("corto", 60));
    }

    @Test
    void elComprobanteDeRestablecimientoSeEmiteYSeValida() {
        String token = servicio.emitirRestablecimiento(7L, 50L);

        var datos = servicio.validarRestablecimiento(token);

        assertTrue(datos.isPresent());
        assertEquals(7L, datos.get().usuarioId());
        assertEquals(50L, datos.get().codigoId());
    }

    @Test
    void elComprobanteDeRestablecimientoNoSirveComoSesion() {
        String token = servicio.emitirRestablecimiento(7L, 50L);

        assertTrue(servicio.validar(token).isEmpty());
    }

    @Test
    void unaSesionNormalNoSirveComoComprobanteDeRestablecimiento() {
        String sesion = servicio.generarToken(7L, "a@b.com", Rol.CLIENTE);

        assertTrue(servicio.validarRestablecimiento(sesion).isEmpty());
    }

    @Test
    void rechazaComprobantesAlteradosAjenosOVencidos() {
        String token = servicio.emitirRestablecimiento(7L, 50L);

        assertTrue(servicio.validarRestablecimiento(token + "x").isEmpty());
        assertTrue(servicio.validarRestablecimiento("basura").isEmpty());
        assertTrue(new JwtService("otra-clave-distinta-con-mas-de-32-caracteres-999", 60)
                .validarRestablecimiento(token).isEmpty());
    }

    @Test
    void informaLaDuracionEnSegundos() {
        assertEquals(3600, servicio.expiraEnSegundos());
    }
}
