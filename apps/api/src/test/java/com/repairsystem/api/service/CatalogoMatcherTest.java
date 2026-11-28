package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.repairsystem.api.domain.ServicioCatalogo;
import com.repairsystem.api.domain.TipoDispositivo;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CatalogoMatcherTest {

    private static ServicioCatalogo servicio(long id, TipoDispositivo tipo, String marca, String modelo, String problema) {
        ServicioCatalogo s = new ServicioCatalogo();
        s.setId(id);
        s.setTipoDispositivo(tipo);
        s.setMarca(marca);
        s.setModelo(modelo);
        s.setProblema(problema);
        s.setHorasEstimadas(BigDecimal.ONE);
        s.setActivo(true);
        return s;
    }

    @Test
    void ignoraMayusculasTildesYEspacios() {
        var catalogo = List.of(servicio(1, TipoDispositivo.CELULAR, "Samsung", null, "Cambio de batería"));

        var r = CatalogoMatcher.buscar(catalogo, TipoDispositivo.CELULAR, "  SAMSUNG ", "Galaxy A54", "cambio de  bateria");

        assertEquals(1L, r.orElseThrow().getId());
    }

    @Test
    void prefiereElServicioDelModeloExactoSobreElGenerico() {
        var catalogo = List.of(
                servicio(1, TipoDispositivo.CELULAR, "Samsung", null, "Cambio de pantalla"),
                servicio(2, TipoDispositivo.CELULAR, "Samsung", "Galaxy A54", "Cambio de pantalla"));

        var r = CatalogoMatcher.buscar(catalogo, TipoDispositivo.CELULAR, "Samsung", "galaxy a54", "Cambio de pantalla");

        assertEquals(2L, r.orElseThrow().getId());
    }

    @Test
    void usaElGenericoCuandoElModeloNoTieneServicioPropio() {
        var catalogo = List.of(
                servicio(1, TipoDispositivo.CELULAR, "Samsung", null, "Cambio de pantalla"),
                servicio(2, TipoDispositivo.CELULAR, "Samsung", "Galaxy A54", "Cambio de pantalla"));

        var r = CatalogoMatcher.buscar(catalogo, TipoDispositivo.CELULAR, "Samsung", "Galaxy S21", "Cambio de pantalla");

        assertEquals(1L, r.orElseThrow().getId());
    }

    @Test
    void noCoincideSiCambiaElTipoLaMarcaOElProblema() {
        var catalogo = List.of(servicio(1, TipoDispositivo.CELULAR, "Samsung", null, "Cambio de pantalla"));

        assertTrue(CatalogoMatcher.buscar(catalogo, TipoDispositivo.TABLET, "Samsung", "X", "Cambio de pantalla").isEmpty());
        assertTrue(CatalogoMatcher.buscar(catalogo, TipoDispositivo.CELULAR, "Apple", "X", "Cambio de pantalla").isEmpty());
        assertTrue(CatalogoMatcher.buscar(catalogo, TipoDispositivo.CELULAR, "Samsung", "X", "No enciende").isEmpty());
    }

    @Test
    void ignoraLosServiciosInactivos() {
        ServicioCatalogo inactivo = servicio(1, TipoDispositivo.CELULAR, "Samsung", null, "Cambio de pantalla");
        inactivo.setActivo(false);

        assertTrue(CatalogoMatcher.buscar(List.of(inactivo), TipoDispositivo.CELULAR, "Samsung", "X", "Cambio de pantalla").isEmpty());
    }
}
