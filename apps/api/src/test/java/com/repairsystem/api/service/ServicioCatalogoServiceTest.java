package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.repairsystem.api.domain.Material;
import com.repairsystem.api.domain.MaterialRequerido;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.ServicioCatalogo;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.TipoDispositivo;
import com.repairsystem.api.presentation.dto.ServicioDtos.MaterialRequeridoRequest;
import com.repairsystem.api.presentation.dto.ServicioDtos.ServicioRequest;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.MaterialRepository;
import com.repairsystem.api.repository.ServicioCatalogoRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ServicioCatalogoServiceTest {

    private final ServicioCatalogoRepository servicios = mock(ServicioCatalogoRepository.class);
    private final MaterialRepository materiales = mock(MaterialRepository.class);
    private final TecnicoRepository tecnicos = mock(TecnicoRepository.class);
    private final ServicioCatalogoService servicio = new ServicioCatalogoService(servicios, materiales, tecnicos);
    private final AuthenticatedUser usuario = new AuthenticatedUser(20L, "t@demo.com", Rol.TECNICO);

    private static Material material(long id, String nombre, String costo) {
        Material m = new Material();
        m.setId(id);
        m.setNombre(nombre);
        m.setCostoUnitario(new BigDecimal(costo));
        m.setActivo(true);
        return m;
    }

    private static ServicioRequest peticion(List<MaterialRequeridoRequest> mats) {
        return new ServicioRequest(TipoDispositivo.CELULAR, " Samsung ", "", "Cambio de pantalla",
                new BigDecimal("2.04"), mats, null);
    }

    private void tecnico() {
        Tecnico t = new Tecnico();
        t.setId(1L);
        when(tecnicos.findByUsuarioId(20L)).thenReturn(Optional.of(t));
        when(servicios.save(any(ServicioCatalogo.class))).thenAnswer(i -> i.getArgument(0));
    }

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
    void creaUnServicioConSusMaterialesYCalculaElCosto() {
        tecnico();
        Material pantalla = material(7L, "Pantalla A54", "180000");
        when(materiales.findAllById(any())).thenReturn(List.of(pantalla));

        var r = servicio.crear(usuario, peticion(List.of(new MaterialRequeridoRequest(7L, new BigDecimal("2")))));

        assertEquals("Samsung", r.marca());
        assertNull(r.modelo());
        assertTrue(r.activo());
        assertEquals(0, new BigDecimal("2.0").compareTo(r.horasEstimadas()));
        assertEquals(1, r.materiales().size());
        assertEquals("Pantalla A54", r.materiales().get(0).nombre());
        assertEquals(0, new BigDecimal("360000").compareTo(r.costoMateriales()));
    }

    @Test
    void creaUnServicioSinMateriales() {
        tecnico();

        var r = servicio.crear(usuario, peticion(null));

        assertTrue(r.materiales().isEmpty());
        assertEquals(0, BigDecimal.ZERO.compareTo(r.costoMateriales()));
    }

    @Test
    void rechazaUnMaterialQueNoExiste() {
        tecnico();

        var ex = assertThrows(ApiException.class,
                () -> servicio.crear(usuario, peticion(List.of(new MaterialRequeridoRequest(99L, BigDecimal.ONE)))));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void rechazaUnMaterialRepetido() {
        tecnico();

        var ex = assertThrows(ApiException.class, () -> servicio.crear(usuario, peticion(List.of(
                new MaterialRequeridoRequest(7L, BigDecimal.ONE), new MaterialRequeridoRequest(7L, BigDecimal.TEN)))));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void actualizarReemplazaLosMateriales() {
        ServicioCatalogo s = servicio(3L, TipoDispositivo.CELULAR, "Samsung", null, "Cambio de pantalla");
        s.getMateriales().add(new MaterialRequerido(7L, BigDecimal.ONE));
        when(servicios.findById(3L)).thenReturn(Optional.of(s));
        Material pasta = material(8L, "Pasta", "8000");
        when(materiales.findAllById(any())).thenReturn(List.of(pasta));

        var r = servicio.actualizar(3L, peticion(List.of(new MaterialRequeridoRequest(8L, BigDecimal.ONE))));

        assertEquals(1, s.getMateriales().size());
        assertEquals(8L, s.getMateriales().get(0).getMaterialId());
        assertEquals(1, r.materiales().size());
    }

    @Test
    void eliminarDesactivaElServicioSinBorrarlo() {
        ServicioCatalogo s = servicio(3L, TipoDispositivo.CELULAR, "Samsung", null, "Cambio de pantalla");
        when(servicios.findById(3L)).thenReturn(Optional.of(s));

        servicio.desactivar(3L);

        assertFalse(s.isActivo());
    }

    @Test
    void desactivarUnServicioInexistenteDa404() {
        var ex = assertThrows(ApiException.class, () -> servicio.desactivar(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void lasOpcionesAgrupanPorMarcaSinRepetirOrtografias() {
        when(servicios.findByActivoTrueOrderByMarcaAscModeloAscProblemaAsc()).thenReturn(List.of(
                servicio(1, TipoDispositivo.PORTATIL, "Lenovo", null, "Mantenimiento"),
                servicio(2, TipoDispositivo.CELULAR, "Samsung", "Galaxy A54", "Cambio de pantalla"),
                servicio(3, TipoDispositivo.CELULAR, "samsung", "Galaxy S21", "Cambio de pantalla"),
                servicio(4, TipoDispositivo.CELULAR, "Samsung", null, "Cambio de batería")));

        var o = servicio.opciones();

        assertEquals(List.of(TipoDispositivo.CELULAR, TipoDispositivo.PORTATIL), o.tipos());
        assertEquals(List.of("Lenovo", "Samsung"), o.marcas());
        assertEquals(List.of(), o.modelosPorMarca().get("Lenovo"));
        assertEquals(List.of("Galaxy A54", "Galaxy S21"), o.modelosPorMarca().get("Samsung"));
        assertEquals(List.of("Cambio de batería", "Cambio de pantalla", "Mantenimiento"), o.problemas());
        assertEquals(4, o.servicios().size());
    }
}
