package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.MetodoPago;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.Pago;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.presentation.dto.PagoDtos.PagoRequest;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.MaterialOrdenRepository;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import com.repairsystem.api.repository.PagoRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class PagoServiceTest {

    private final OrdenReparacionRepository ordenes = mock(OrdenReparacionRepository.class);
    private final MaterialOrdenRepository materialesOrden = mock(MaterialOrdenRepository.class);
    private final PagoRepository pagos = mock(PagoRepository.class);
    private final PagoService servicio = new PagoService(ordenes, materialesOrden, pagos);

    /** Orden con 100.000 de mano de obra, sin materiales y con un abono previo de 30.000. */
    private OrdenReparacion ordenConAbono(EstadoOrden estado) {
        OrdenReparacion o = new OrdenReparacion();
        o.setEstado(estado);
        o.setCostoManoObra(new BigDecimal("100000"));
        when(ordenes.findById(1L)).thenReturn(Optional.of(o));
        when(materialesOrden.findByOrdenIdOrderByFechaAscIdAsc(null)).thenReturn(List.of());
        Pago previo = new Pago();
        previo.setMonto(new BigDecimal("30000"));
        previo.setMetodo(MetodoPago.EFECTIVO);
        previo.setFecha(Instant.now());
        when(pagos.findByOrdenIdOrderByFechaAscIdAsc(1L)).thenReturn(List.of(previo));
        return o;
    }

    @Test
    void elTecnicoVeElTotalLoPagadoYElSaldo() {
        ordenConAbono(EstadoOrden.EN_REPARACION);

        var resumen = servicio.resumen(new AuthenticatedUser(7L, "t@demo.com", Rol.TECNICO), 1L);

        assertEquals(0, new BigDecimal("100000").compareTo(resumen.total()));
        assertEquals(0, new BigDecimal("30000").compareTo(resumen.pagado()));
        assertEquals(0, new BigDecimal("70000").compareTo(resumen.saldoPendiente()));
    }

    @Test
    void unAbonoQueSuperaElSaldoDa409() {
        ordenConAbono(EstadoOrden.EN_REPARACION);

        var ex = assertThrows(ApiException.class,
                () -> servicio.registrar(1L, new PagoRequest(new BigDecimal("80000"), MetodoPago.EFECTIVO, null)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void unAbonoQueCompletaElSaldoDejaElSaldoEnCero() {
        ordenConAbono(EstadoOrden.REPARADO);

        var resumen = servicio.registrar(1L, new PagoRequest(new BigDecimal("70000"), MetodoPago.TRANSFERENCIA, "Saldo"));

        assertEquals(0, BigDecimal.ZERO.compareTo(resumen.saldoPendiente()));
        assertEquals(2, resumen.pagos().size());
    }

    @Test
    void noSeRegistranAbonosEnUnaOrdenCancelada() {
        ordenConAbono(EstadoOrden.CANCELADO);

        var ex = assertThrows(ApiException.class,
                () -> servicio.registrar(1L, new PagoRequest(BigDecimal.TEN, MetodoPago.EFECTIVO, null)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }
}
