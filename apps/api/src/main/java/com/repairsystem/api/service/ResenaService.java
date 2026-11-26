package com.repairsystem.api.service;

import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.Resena;
import com.repairsystem.api.domain.TipoNotificacion;
import com.repairsystem.api.presentation.dto.OrdenDtos.ResenaResponse;
import com.repairsystem.api.presentation.dto.ResenaDtos.CrearResenaRequest;
import com.repairsystem.api.presentation.dto.ResenaDtos.ResenaTecnicoResponse;
import com.repairsystem.api.presentation.dto.ResenaDtos.ResenasResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import com.repairsystem.api.repository.ResenaRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reseñas de los clientes: una por reparación, solo después de la entrega (RF-015, D-09). */
@Service
public class ResenaService {

    private final ResenaRepository resenas;
    private final OrdenReparacionRepository ordenes;
    private final Notificador notificador;

    public ResenaService(
            ResenaRepository resenas, OrdenReparacionRepository ordenes, Notificador notificador) {
        this.resenas = resenas;
        this.ordenes = ordenes;
        this.notificador = notificador;
    }

    @Transactional
    public ResenaResponse crear(AuthenticatedUser usuario, Long ordenId, CrearResenaRequest r) {
        OrdenReparacion orden = ordenes.findById(ordenId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Orden no encontrada"));
        var cliente = orden.getDispositivo().getCliente();
        if (!cliente.getUsuario().getId().equals(usuario.id())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Orden no encontrada");
        }
        if (orden.getEstado() != EstadoOrden.ENTREGADO) {
            throw new ApiException(HttpStatus.CONFLICT, "Podrás dejar tu reseña cuando te entreguen el equipo");
        }
        if (resenas.existsByOrdenId(ordenId)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya dejaste una reseña para esta reparación");
        }
        Resena n = new Resena();
        n.setOrden(orden);
        n.setCliente(cliente);
        n.setCalificacion(r.calificacion().shortValue());
        n.setComentario(r.comentario() == null || r.comentario().isBlank() ? null : r.comentario().trim());
        Resena guardada = resenas.save(n);
        var u = cliente.getUsuario();
        notificador.aTecnicos(TipoNotificacion.RESENA_NUEVA, "Nueva reseña: " + n.getCalificacion() + " de 5",
                u.getNombres() + " " + u.getApellidos() + " calificó la reparación " + orden.getCodigoSeguimiento() + ".",
                "/taller/resenas");
        return aRespuesta(guardada);
    }

    @Transactional(readOnly = true)
    public ResenasResponse listar() {
        return new ResenasResponse(
                promedioRedondeado(resenas.promedio()),
                resenas.count(),
                resenas.findTop100ByOrderByFechaDescIdDesc().stream().map(ResenaTecnicoResponse::de).toList());
    }

    /** Promedio con un decimal. Es null si todavía no hay reseñas. */
    static BigDecimal promedioRedondeado(Double promedio) {
        return promedio == null ? null : BigDecimal.valueOf(promedio).setScale(1, RoundingMode.HALF_UP);
    }

    /** La reseña de una orden, para mostrarla en su detalle. Es null si todavía no hay. */
    @Transactional(readOnly = true)
    public ResenaResponse deOrden(Long ordenId) {
        return resenas.findByOrdenId(ordenId).map(ResenaService::aRespuesta).orElse(null);
    }

    static ResenaResponse aRespuesta(Resena r) {
        return new ResenaResponse(r.getId(), r.getOrden().getId(), r.getCalificacion(), r.getComentario(), r.getFecha());
    }
}
