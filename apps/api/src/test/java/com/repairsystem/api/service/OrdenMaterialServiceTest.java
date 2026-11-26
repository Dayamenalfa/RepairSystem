package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.Material;
import com.repairsystem.api.domain.MaterialOrden;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.TipoNotificacion;
import com.repairsystem.api.presentation.dto.MaterialDtos.UsarMaterialRequest;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.MaterialOrdenRepository;
import com.repairsystem.api.repository.MaterialRepository;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class OrdenMaterialServiceTest {

    private final OrdenReparacionRepository ordenes = mock(OrdenReparacionRepository.class);
    private final MaterialRepository materiales = mock(MaterialRepository.class);
    private final MaterialOrdenRepository materialesOrden = mock(MaterialOrdenRepository.class);
    private final RegistroNotificador notificador = new RegistroNotificador();
    private final OrdenMaterialService servicio =
            new OrdenMaterialService(ordenes, materiales, materialesOrden, notificador);

    private OrdenReparacion orden(EstadoOrden estado) {
        OrdenReparacion o = new OrdenReparacion();
        o.setEstado(estado);
        when(ordenes.findById(1L)).thenReturn(Optional.of(o));
        return o;
    }

    private Material material(String stock) {
        Material m = new Material();
        m.setNombre("Pasta térmica");
        m.setStock(new BigDecimal(stock));
        m.setStockMinimo(new BigDecimal("2"));
        m.setCostoUnitario(new BigDecimal("8000"));
        m.setActivo(true);
        when(materiales.findById(5L)).thenReturn(Optional.of(m));
        return m;
    }

    @Test
    void usarUnMaterialDescuentaElStockYGuardaElCostoDeEseMomento() {
        orden(EstadoOrden.EN_REPARACION);
        Material m = material("10");
        when(materialesOrden.save(any(MaterialOrden.class))).thenAnswer(i -> i.getArgument(0));

        var respuesta = servicio.agregar(1L, new UsarMaterialRequest(5L, new BigDecimal("2")));

        assertEquals(0, new BigDecimal("8").compareTo(m.getStock()));
        assertEquals(0, new BigDecimal("8000").compareTo(respuesta.costoUnitario()));
        assertEquals(0, new BigDecimal("2").compareTo(respuesta.cantidad()));
    }

    @Test
    void sinStockSuficienteDa409YNoDescuentaNada() {
        orden(EstadoOrden.EN_REPARACION);
        Material m = material("1");

        var ex = assertThrows(ApiException.class,
                () -> servicio.agregar(1L, new UsarMaterialRequest(5L, new BigDecimal("3"))));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals(0, new BigDecimal("1").compareTo(m.getStock()));
    }

    @Test
    void noSePuedenAgregarMaterialesAUnaOrdenEntregadaOCancelada() {
        orden(EstadoOrden.ENTREGADO);
        material("10");

        var ex = assertThrows(ApiException.class,
                () -> servicio.agregar(1L, new UsarMaterialRequest(5L, BigDecimal.ONE)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void avisaAlTecnicoCuandoElMaterialQuedaEnElMinimoOPorDebajo() {
        orden(EstadoOrden.EN_REPARACION);
        material("5");
        when(materialesOrden.save(any(MaterialOrden.class))).thenAnswer(i -> i.getArgument(0));

        servicio.agregar(1L, new UsarMaterialRequest(5L, new BigDecimal("3")));

        var avisos = notificador.de(TipoNotificacion.STOCK_BAJO);
        assertEquals(1, avisos.size());
        assertEquals(RegistroNotificador.Destino.TECNICOS, avisos.get(0).destino());
        assertEquals("/taller/materiales", avisos.get(0).enlace());
        assertTrue(avisos.get(0).mensaje().contains("Pasta térmica"));
    }

    @Test
    void noAvisaSiElStockSigueSobreElMinimo() {
        orden(EstadoOrden.EN_REPARACION);
        material("10");
        when(materialesOrden.save(any(MaterialOrden.class))).thenAnswer(i -> i.getArgument(0));

        servicio.agregar(1L, new UsarMaterialRequest(5L, new BigDecimal("3")));

        assertTrue(notificador.avisos.isEmpty());
    }

    @Test
    void noRepiteElAvisoSiElMaterialYaEstabaEnAlerta() {
        orden(EstadoOrden.EN_REPARACION);
        material("2");
        when(materialesOrden.save(any(MaterialOrden.class))).thenAnswer(i -> i.getArgument(0));

        servicio.agregar(1L, new UsarMaterialRequest(5L, BigDecimal.ONE));

        assertTrue(notificador.avisos.isEmpty());
    }
}
