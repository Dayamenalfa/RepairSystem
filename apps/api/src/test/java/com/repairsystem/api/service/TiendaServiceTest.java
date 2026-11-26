package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.repairsystem.api.domain.CategoriaTienda;
import com.repairsystem.api.domain.EnlaceTienda;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.presentation.dto.TiendaDtos.EnlaceTiendaRequest;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.EnlaceTiendaRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class TiendaServiceTest {

    private final EnlaceTiendaRepository enlaces = mock(EnlaceTiendaRepository.class);
    private final TecnicoRepository tecnicos = mock(TecnicoRepository.class);
    private final TiendaService servicio = new TiendaService(enlaces, tecnicos);
    private final AuthenticatedUser tecnicoUsuario = new AuthenticatedUser(20L, "t@demo.com", Rol.TECNICO);

    TiendaServiceTest() {
        Tecnico t = new Tecnico();
        t.setId(1L);
        when(tecnicos.findByUsuarioId(20L)).thenReturn(Optional.of(t));
        when(enlaces.save(any(EnlaceTienda.class))).thenAnswer(i -> {
            EnlaceTienda e = i.getArgument(0);
            e.setId(9L);
            return e;
        });
        when(enlaces.findByActivoTrueOrderByMarcaAscNombreAsc()).thenReturn(List.of(
                enlace(1, "Samsung", "Galaxy A54", CategoriaTienda.PANTALLAS, "Pantalla A54", "Mercado Libre"),
                enlace(2, "samsung", null, CategoriaTienda.BATERIAS, "Batería universal", "Tienda Local"),
                enlace(3, "Samsung", "Galaxy S23", CategoriaTienda.PANTALLAS, "Pantalla S23", "Mercado Libre"),
                enlace(4, "Sony", "PlayStation 5", CategoriaTienda.CONTROLES, "Control DualSense", "Mercado Libre"),
                enlace(5, "Lenovo", null, CategoriaTienda.OTROS, "Pasta térmica", "Tienda Local")));
    }

    private static EnlaceTienda enlace(long id, String marca, String modelo, CategoriaTienda c, String nombre, String tienda) {
        EnlaceTienda e = new EnlaceTienda();
        e.setId(id);
        e.setMarca(marca);
        e.setModelo(modelo);
        e.setCategoria(c);
        e.setNombre(nombre);
        e.setUrl("https://tienda.test/" + id);
        e.setTienda(tienda);
        e.setActivo(true);
        return e;
    }

    private static List<Long> ids(List<com.repairsystem.api.presentation.dto.TiendaDtos.EnlaceTiendaResponse> lista) {
        return lista.stream().map(e -> e.id()).toList();
    }

    private static HttpStatus estadoDe(Runnable accion) {
        return assertThrows(ApiException.class, accion::run).getStatus();
    }

    // ---- consultar ----

    @Test
    void lasMarcasSeAgrupanSinImportarMayusculasYSeCuentan() {
        var marcas = servicio.marcas();

        assertEquals(List.of("Lenovo", "Samsung", "Sony"), marcas.stream().map(m -> m.marca()).toList());
        assertEquals(List.of(1L, 3L, 1L), marcas.stream().map(m -> m.cantidad()).toList());
    }

    @Test
    void sinFiltrosDevuelveTodosLosEnlaces() {
        assertEquals(5, servicio.buscar(null, null, null, null).size());
        assertEquals(5, servicio.buscar("  ", "", null, "").size());
    }

    @Test
    void filtraPorMarcaSinImportarMayusculas() {
        assertEquals(List.of(1L, 2L, 3L), ids(servicio.buscar("SAMSUNG", null, null, null)));
    }

    @Test
    void conUnModeloTraeEseModeloMasLosEnlacesGeneralesDeLaMarca() {
        assertEquals(List.of(1L, 2L), ids(servicio.buscar("Samsung", "galaxy a54", null, null)));
    }

    @Test
    void filtraPorCategoria() {
        assertEquals(List.of(1L, 3L), ids(servicio.buscar("Samsung", null, CategoriaTienda.PANTALLAS, null)));
    }

    @Test
    void elBuscadorMiraNombreMarcaModeloYTienda() {
        assertEquals(List.of(2L), ids(servicio.buscar(null, null, null, "universal")));
        assertEquals(List.of(4L), ids(servicio.buscar(null, null, null, "playstation")));
        assertEquals(List.of(2L, 5L), ids(servicio.buscar(null, null, null, "TIENDA LOCAL")));
        assertTrue(servicio.buscar(null, null, null, "inexistente").isEmpty());
    }

    // ---- administrar ----

    private static EnlaceTiendaRequest pedido() {
        return new EnlaceTiendaRequest("  Samsung ", "   ", CategoriaTienda.CABLES, " Cable USB-C ",
                " https://tienda.test/cable ", " Mercado Libre ");
    }

    @Test
    void creaUnEnlaceLimpiandoLosTextos() {
        var r = servicio.crear(tecnicoUsuario, pedido());

        assertEquals(9L, r.id());
        assertEquals("Samsung", r.marca());
        assertNull(r.modelo());
        assertEquals(CategoriaTienda.CABLES, r.categoria());
        assertEquals("Cable USB-C", r.nombre());
        assertEquals("https://tienda.test/cable", r.url());
        assertEquals("Mercado Libre", r.tienda());
    }

    @Test
    void unUsuarioSinPerfilDeTecnicoNoCreaEnlaces() {
        var otro = new AuthenticatedUser(99L, "x@demo.com", Rol.TECNICO);
        assertEquals(HttpStatus.FORBIDDEN, estadoDe(() -> servicio.crear(otro, pedido())));
    }

    @Test
    void actualizaUnEnlaceExistente() {
        EnlaceTienda e = enlace(3, "Sony", null, CategoriaTienda.OTROS, "Viejo", "Otra");
        when(enlaces.findById(3L)).thenReturn(Optional.of(e));

        var r = servicio.actualizar(3L, pedido());

        assertEquals("Samsung", e.getMarca());
        assertEquals("Cable USB-C", r.nombre());
        assertEquals(3L, r.id());
    }

    @Test
    void noActualizaNiBorraUnEnlaceInexistenteODesactivado() {
        assertEquals(HttpStatus.NOT_FOUND, estadoDe(() -> servicio.actualizar(3L, pedido())));
        assertEquals(HttpStatus.NOT_FOUND, estadoDe(() -> servicio.eliminar(3L)));

        EnlaceTienda inactivo = enlace(4, "Sony", null, CategoriaTienda.OTROS, "Viejo", "Otra");
        inactivo.setActivo(false);
        when(enlaces.findById(4L)).thenReturn(Optional.of(inactivo));
        assertEquals(HttpStatus.NOT_FOUND, estadoDe(() -> servicio.eliminar(4L)));
    }

    @Test
    void eliminarSoloDesactivaElEnlace() {
        EnlaceTienda e = enlace(3, "Sony", null, CategoriaTienda.OTROS, "Viejo", "Otra");
        when(enlaces.findById(3L)).thenReturn(Optional.of(e));

        servicio.eliminar(3L);

        assertFalse(e.isActivo());
    }
}
