package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.repairsystem.api.domain.TipoNotificacion;
import com.repairsystem.api.domain.Cliente;
import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.Prioridad;
import com.repairsystem.api.domain.Resena;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.presentation.dto.ResenaDtos.CrearResenaRequest;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import com.repairsystem.api.repository.ResenaRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ResenaServiceTest {

    private final ResenaRepository resenas = mock(ResenaRepository.class);
    private final OrdenReparacionRepository ordenes = mock(OrdenReparacionRepository.class);
    private final RegistroNotificador notificador = new RegistroNotificador();
    private final ResenaService servicio = new ResenaService(resenas, ordenes, notificador);

    private final AuthenticatedUser clienteUsuario = new AuthenticatedUser(10L, "c@demo.com", Rol.CLIENTE);
    private final Cliente cliente = TestDatos.cliente(5L, 10L);

    ResenaServiceTest() {
        when(resenas.save(any(Resena.class))).thenAnswer(i -> {
            Resena r = i.getArgument(0);
            r.setId(3L);
            return r;
        });
    }

    private OrdenReparacion orden(EstadoOrden estado) {
        OrdenReparacion o = TestDatos.orden(7, cliente, estado, Prioridad.NORMAL, "2");
        when(ordenes.findById(7L)).thenReturn(Optional.of(o));
        return o;
    }

    private static CrearResenaRequest resena(int calificacion, String comentario) {
        return new CrearResenaRequest(calificacion, comentario);
    }

    private static HttpStatus estadoDe(Runnable accion) {
        return assertThrows(ApiException.class, accion::run).getStatus();
    }

    @Test
    void elClienteResenaUnaReparacionEntregada() {
        orden(EstadoOrden.ENTREGADO);

        var r = servicio.crear(clienteUsuario, 7L, resena(5, "  Excelente servicio  "));

        assertEquals(3L, r.id());
        assertEquals(7L, r.ordenId());
        assertEquals(5, r.calificacion());
        assertEquals("Excelente servicio", r.comentario());
    }

    @Test
    void elComentarioEsOpcional() {
        orden(EstadoOrden.ENTREGADO);
        assertNull(servicio.crear(clienteUsuario, 7L, resena(4, "   ")).comentario());
    }

    @Test
    void soloSePuedeResenarCuandoYaSeEntregoElEquipo() {
        orden(EstadoOrden.REPARADO);
        assertEquals(HttpStatus.CONFLICT, estadoDe(() -> servicio.crear(clienteUsuario, 7L, resena(5, null))));
    }

    @Test
    void soloSeAdmiteUnaResenaPorReparacion() {
        orden(EstadoOrden.ENTREGADO);
        when(resenas.existsByOrdenId(7L)).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT, estadoDe(() -> servicio.crear(clienteUsuario, 7L, resena(5, null))));
    }

    @Test
    void unClienteNoResenaLaReparacionDeOtro() {
        OrdenReparacion ajena = TestDatos.orden(7, TestDatos.cliente(6L, 99L), EstadoOrden.ENTREGADO, Prioridad.NORMAL, "2");
        when(ordenes.findById(7L)).thenReturn(Optional.of(ajena));
        assertEquals(HttpStatus.NOT_FOUND, estadoDe(() -> servicio.crear(clienteUsuario, 7L, resena(5, null))));
        assertEquals(HttpStatus.NOT_FOUND, estadoDe(() -> servicio.crear(clienteUsuario, 404L, resena(5, null))));
    }

    @Test
    void elTecnicoVeElPromedioRedondeadoAUnDecimalYLasResenas() {
        OrdenReparacion o = orden(EstadoOrden.ENTREGADO);
        Resena r = new Resena();
        r.setId(3L);
        r.setOrden(o);
        r.setCliente(cliente);
        r.setCalificacion((short) 4);
        r.setComentario("Bien");
        when(resenas.promedio()).thenReturn(4.25);
        when(resenas.count()).thenReturn(2L);
        when(resenas.findTop100ByOrderByFechaDescIdDesc()).thenReturn(List.of(r));

        var respuesta = servicio.listar();

        assertEquals(new BigDecimal("4.3"), respuesta.promedio());
        assertEquals(2L, respuesta.total());
        assertEquals("Samsung Galaxy A54", respuesta.resenas().get(0).dispositivo());
        assertEquals("Carlos Demo", respuesta.resenas().get(0).clienteNombre());
        assertEquals("RS-7", respuesta.resenas().get(0).codigoSeguimiento());
    }

    @Test
    void sinResenasElPromedioEsNulo() {
        when(resenas.promedio()).thenReturn(null);
        var respuesta = servicio.listar();
        assertNull(respuesta.promedio());
        assertEquals(0L, respuesta.total());
        assertTrue(respuesta.resenas().isEmpty());
    }

    @Test
    void elDetalleDeUnaOrdenSinResenaDevuelveNulo() {
        assertNull(servicio.deOrden(7L));
    }

    @Test
    void unaResenaNuevaAvisaAlTecnico() {
        orden(EstadoOrden.ENTREGADO);

        servicio.crear(clienteUsuario, 7L, resena(4, null));

        var aviso = notificador.de(TipoNotificacion.RESENA_NUEVA).get(0);
        assertEquals(RegistroNotificador.Destino.TECNICOS, aviso.destino());
        assertEquals("Nueva reseña: 4 de 5", aviso.titulo());
        assertEquals("/taller/resenas", aviso.enlace());
    }

    @Test
    void siLaResenaNoSePuedeCrearNoSeAvisa() {
        orden(EstadoOrden.REPARADO);
        estadoDe(() -> servicio.crear(clienteUsuario, 7L, resena(5, null)));
        assertTrue(notificador.avisos.isEmpty());
    }
}
