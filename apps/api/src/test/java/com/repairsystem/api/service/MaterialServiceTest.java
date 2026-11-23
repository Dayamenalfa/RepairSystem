package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.repairsystem.api.domain.CompraMaterial;
import com.repairsystem.api.domain.Material;
import com.repairsystem.api.presentation.dto.MaterialDtos.CompraRequest;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.CompraMaterialRepository;
import com.repairsystem.api.repository.MaterialRepository;
import com.repairsystem.api.repository.ProveedorRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class MaterialServiceTest {

    private final MaterialRepository materiales = mock(MaterialRepository.class);
    private final CompraMaterialRepository compras = mock(CompraMaterialRepository.class);
    private final ProveedorRepository proveedores = mock(ProveedorRepository.class);
    private final TecnicoRepository tecnicos = mock(TecnicoRepository.class);
    private final MaterialService servicio = new MaterialService(materiales, compras, proveedores, tecnicos);

    private static Material material(String stock, String costo) {
        Material m = new Material();
        m.setNombre("Batería");
        m.setStock(new BigDecimal(stock));
        m.setCostoUnitario(new BigDecimal(costo));
        m.setStockMinimo(new BigDecimal("3"));
        m.setActivo(true);
        return m;
    }

    @Test
    void laCompraSumaStockYActualizaElCostoUnitario() {
        Material m = material("2", "10");
        when(materiales.findById(1L)).thenReturn(Optional.of(m));
        when(compras.save(any(CompraMaterial.class))).thenAnswer(i -> i.getArgument(0));

        var respuesta = servicio.registrarCompra(1L, new CompraRequest(new BigDecimal("3"), new BigDecimal("90"), null, null));

        assertEquals(0, new BigDecimal("5").compareTo(m.getStock()));
        assertEquals(0, new BigDecimal("30.00").compareTo(m.getCostoUnitario()));
        assertEquals(0, new BigDecimal("3").compareTo(respuesta.cantidad()));
    }

    @Test
    void unaCompraGratuitaNoCambiaElCostoUnitario() {
        Material m = material("2", "10");
        when(materiales.findById(1L)).thenReturn(Optional.of(m));
        when(compras.save(any(CompraMaterial.class))).thenAnswer(i -> i.getArgument(0));

        servicio.registrarCompra(1L, new CompraRequest(new BigDecimal("1"), BigDecimal.ZERO, null, null));

        assertEquals(0, new BigDecimal("3").compareTo(m.getStock()));
        assertEquals(0, new BigDecimal("10").compareTo(m.getCostoUnitario()));
    }

    @Test
    void comprarUnMaterialInexistenteDa404() {
        when(materiales.findById(9L)).thenReturn(Optional.empty());

        var ex = assertThrows(ApiException.class,
                () -> servicio.registrarCompra(9L, new CompraRequest(BigDecimal.ONE, BigDecimal.TEN, null, null)));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }
}
