package com.repairsystem.api.service;

import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.Pago;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.presentation.dto.PagoDtos.PagoRequest;
import com.repairsystem.api.presentation.dto.PagoDtos.PagosResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.MaterialOrdenRepository;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import com.repairsystem.api.repository.PagoRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Abonos de las órdenes y saldo pendiente (RF-018). */
@Service
public class PagoService {

    private final OrdenReparacionRepository ordenes;
    private final MaterialOrdenRepository materialesOrden;
    private final PagoRepository pagos;

    public PagoService(
            OrdenReparacionRepository ordenes, MaterialOrdenRepository materialesOrden, PagoRepository pagos) {
        this.ordenes = ordenes;
        this.materialesOrden = materialesOrden;
        this.pagos = pagos;
    }

    @Transactional(readOnly = true)
    public PagosResponse resumen(AuthenticatedUser usuario, Long ordenId) {
        OrdenReparacion orden = visible(usuario, ordenId);
        return PagosResponse.de(pagos.findByOrdenIdOrderByFechaAscIdAsc(ordenId), total(orden));
    }

    @Transactional
    public PagosResponse registrar(Long ordenId, PagoRequest r) {
        OrdenReparacion orden = ordenes.findById(ordenId).orElseThrow(PagoService::noEncontrada);
        if (orden.getEstado() == EstadoOrden.CANCELADO) {
            throw new ApiException(HttpStatus.CONFLICT, "No se pueden registrar abonos en una orden cancelada");
        }
        List<Pago> existentes = pagos.findByOrdenIdOrderByFechaAscIdAsc(ordenId);
        BigDecimal total = total(orden);
        BigDecimal saldo = total.subtract(CostosOrden.pagado(existentes));
        if (r.monto().compareTo(saldo) > 0) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "El abono supera el saldo pendiente (" + saldo.stripTrailingZeros().toPlainString() + ")");
        }
        Pago pago = new Pago();
        pago.setOrden(orden);
        pago.setMonto(r.monto());
        pago.setMetodo(r.metodo());
        pago.setFecha(Instant.now());
        pago.setNotas(r.notas() == null || r.notas().isBlank() ? null : r.notas().trim());
        pagos.save(pago);

        List<Pago> todos = new ArrayList<>(existentes);
        todos.add(pago);
        return PagosResponse.de(todos, total);
    }

    private BigDecimal total(OrdenReparacion orden) {
        return orden.getCostoManoObra()
                .add(CostosOrden.materiales(materialesOrden.findByOrdenIdOrderByFechaAscIdAsc(orden.getId())));
    }

    private OrdenReparacion visible(AuthenticatedUser usuario, Long id) {
        OrdenReparacion o = ordenes.findById(id).orElseThrow(PagoService::noEncontrada);
        if (usuario.rol() == Rol.CLIENTE
                && !o.getDispositivo().getCliente().getUsuario().getId().equals(usuario.id())) {
            throw noEncontrada();
        }
        return o;
    }

    private static ApiException noEncontrada() {
        return new ApiException(HttpStatus.NOT_FOUND, "Orden no encontrada");
    }
}
