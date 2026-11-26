package com.repairsystem.api.service;

import com.repairsystem.api.domain.Cliente;
import com.repairsystem.api.domain.Dispositivo;
import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.OrdenEstadoHistorial;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.Prioridad;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.TipoNotificacion;
import com.repairsystem.api.presentation.dto.DispositivoDtos.DispositivoResponse;
import com.repairsystem.api.presentation.dto.OrdenDtos.AccionAprobacion;
import com.repairsystem.api.presentation.dto.OrdenDtos.AjustarCostosRequest;
import com.repairsystem.api.presentation.dto.OrdenDtos.CambiarEstadoRequest;
import com.repairsystem.api.presentation.dto.OrdenDtos.CambiarPrioridadRequest;
import com.repairsystem.api.presentation.dto.OrdenDtos.CrearOrdenRequest;
import com.repairsystem.api.presentation.dto.OrdenDtos.OrdenDetalleResponse;
import com.repairsystem.api.presentation.dto.OrdenDtos.MaterialUsadoResponse;
import com.repairsystem.api.presentation.dto.OrdenDtos.OrdenResponse;
import com.repairsystem.api.presentation.dto.OrdenDtos.PagoResponse;
import com.repairsystem.api.presentation.dto.OrdenDtos.PasoLineaTiempo;
import com.repairsystem.api.presentation.dto.OrdenDtos.RespuestaOrdenRequest;
import com.repairsystem.api.presentation.dto.OrdenDtos.SeguimientoResponse;
import com.repairsystem.api.presentation.dto.PageResponse;
import com.repairsystem.api.presentation.dto.PagoDtos.PagosResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.ClienteRepository;
import com.repairsystem.api.repository.DispositivoRepository;
import com.repairsystem.api.repository.MaterialOrdenRepository;
import com.repairsystem.api.repository.OrdenBusquedaRepository;
import com.repairsystem.api.repository.OrdenEstadoHistorialRepository;
import com.repairsystem.api.repository.OrdenFiltro;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import com.repairsystem.api.repository.PagoRepository;
import com.repairsystem.api.repository.FotoOrdenRepository;
import com.repairsystem.api.repository.ResenaRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.repository.UsuarioRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Órdenes de reparación: recepción, seguimiento, cambios de estado y costos (RF-006, RF-007). */
@Service
public class OrdenService {

    private static final int GARANTIA_POR_DEFECTO_DIAS = 30;

    private final OrdenReparacionRepository ordenes;
    private final OrdenBusquedaRepository busqueda;
    private final OrdenEstadoHistorialRepository historial;
    private final DispositivoRepository dispositivos;
    private final ClienteRepository clientes;
    private final TecnicoRepository tecnicos;
    private final UsuarioRepository usuarios;
    private final CodigoSeguimientoGenerator generador;
    private final MaterialOrdenRepository materialesOrden;
    private final PagoRepository pagos;
    private final ResenaRepository resenas;
    private final FotoOrdenRepository fotos;
    private final AgendaService agenda;
    private final Notificador notificador;

    public OrdenService(
            OrdenReparacionRepository ordenes,
            OrdenBusquedaRepository busqueda,
            OrdenEstadoHistorialRepository historial,
            DispositivoRepository dispositivos,
            ClienteRepository clientes,
            TecnicoRepository tecnicos,
            UsuarioRepository usuarios,
            CodigoSeguimientoGenerator generador,
            MaterialOrdenRepository materialesOrden,
            PagoRepository pagos,
            ResenaRepository resenas,
            FotoOrdenRepository fotos,
            AgendaService agenda,
            Notificador notificador) {
        this.ordenes = ordenes;
        this.busqueda = busqueda;
        this.historial = historial;
        this.dispositivos = dispositivos;
        this.clientes = clientes;
        this.tecnicos = tecnicos;
        this.usuarios = usuarios;
        this.generador = generador;
        this.materialesOrden = materialesOrden;
        this.pagos = pagos;
        this.resenas = resenas;
        this.fotos = fotos;
        this.agenda = agenda;
        this.notificador = notificador;
    }

    @Transactional(readOnly = true)
    public PageResponse<OrdenResponse> listar(AuthenticatedUser usuario, OrdenFiltro filtro, int page, int size) {
        OrdenFiltro efectivo = filtro;
        if (usuario.rol() == Rol.CLIENTE) {
            Cliente cliente = clientes.findByUsuarioId(usuario.id())
                    .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Tu usuario no tiene perfil de cliente"));
            efectivo = new OrdenFiltro(filtro.estado(), filtro.grupo(), filtro.prioridad(),
                    filtro.dispositivoId(), cliente.getId(), filtro.desde(), filtro.hasta());
        }
        var paginacion = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        return PageResponse.de(busqueda.buscar(efectivo, paginacion), this::aRespuesta);
    }

    @Transactional(readOnly = true)
    public OrdenDetalleResponse detalle(AuthenticatedUser usuario, Long id) {
        return aDetalle(visible(usuario, id));
    }

    @Transactional
    public OrdenDetalleResponse crear(AuthenticatedUser usuario, CrearOrdenRequest r) {
        Tecnico tecnico = tecnicos.findByUsuarioId(usuario.id())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Tu usuario no tiene perfil de técnico"));
        Cliente cliente = clientes.findById(r.clienteId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cliente no encontrado"));
        Dispositivo dispositivo = dispositivos.findById(r.dispositivoId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Dispositivo no encontrado"));
        if (!dispositivo.getCliente().getId().equals(cliente.getId()) || !dispositivo.isActivo()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El dispositivo no pertenece a ese cliente");
        }

        OrdenReparacion o = new OrdenReparacion();
        o.setCodigoSeguimiento(codigoUnico());
        o.setDispositivo(dispositivo);
        o.setTecnico(tecnico);
        o.setFallaReportada(r.fallaReportada().trim());
        o.setEstado(EstadoOrden.RECIBIDO);
        o.setPrioridad(r.prioridad() == null ? Prioridad.NORMAL : r.prioridad());
        o.setHorasEstimadas(r.horasEstimadas() == null ? BigDecimal.ZERO : r.horasEstimadas());
        o.setCostoManoObra(BigDecimal.ZERO);
        o.setGarantiaDias(r.garantiaDias() == null ? GARANTIA_POR_DEFECTO_DIAS : r.garantiaDias());
        ordenes.save(o);
        registrar(o, EstadoOrden.RECIBIDO, "Equipo recibido en el taller", usuario.id());
        agenda.replanificar();
        notificador.aUsuario(cliente.getUsuario().getId(), TipoNotificacion.ORDEN_CREADA,
                "Recibimos tu equipo",
                "Tu " + TextosNotificacion.equipo(dispositivo) + " ya está en el taller. Código de seguimiento: "
                        + o.getCodigoSeguimiento() + ".",
                enlaceCliente(o));
        return aDetalle(o);
    }

    @Transactional
    public OrdenDetalleResponse cambiarEstado(AuthenticatedUser usuario, Long id, CambiarEstadoRequest r) {
        OrdenReparacion o = ordenes.findById(id).orElseThrow(OrdenService::noEncontrada);
        EstadoOrden destino = r.estado();
        if (!o.getEstado().puedePasarA(destino)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "No se puede pasar de " + o.getEstado() + " a " + destino);
        }
        o.setEstado(destino);
        if (r.diagnostico() != null && !r.diagnostico().isBlank()) {
            o.setDiagnostico(r.diagnostico().trim());
        }
        if (destino == EstadoOrden.ENTREGADO) {
            o.setFechaEntrega(Instant.now());
        }
        registrar(o, destino, r.nota(), usuario.id());
        agenda.replanificar();
        avisarCambioDeEstado(o);
        return aDetalle(o);
    }

    @Transactional
    public OrdenResponse cambiarPrioridad(Long id, CambiarPrioridadRequest r) {
        OrdenReparacion o = ordenes.findById(id).orElseThrow(OrdenService::noEncontrada);
        o.setPrioridad(r.prioridad());
        agenda.replanificar();
        return aRespuesta(o);
    }

    /**
     * El cliente responde cuando el técnico dejó la orden en ESPERANDO_APROBACION (por ejemplo, por un costo
     * extra encontrado en el diagnóstico): aprobar sigue con la reparación y rechazar cancela la orden.
     */
    @Transactional
    public OrdenDetalleResponse responderAprobacion(AuthenticatedUser usuario, Long id, RespuestaOrdenRequest r) {
        OrdenReparacion o = visible(usuario, id);
        if (o.getEstado() != EstadoOrden.ESPERANDO_APROBACION) {
            throw new ApiException(HttpStatus.CONFLICT, "Esta reparación no está esperando tu aprobación");
        }
        if (r.accion() == AccionAprobacion.APROBAR) {
            o.setEstado(EstadoOrden.EN_REPARACION);
            registrar(o, EstadoOrden.EN_REPARACION, "El cliente aprobó continuar con la reparación", usuario.id());
        } else {
            o.setEstado(EstadoOrden.CANCELADO);
            String motivo = r.motivo() == null || r.motivo().isBlank() ? "" : ". Motivo: " + r.motivo().trim();
            registrar(o, EstadoOrden.CANCELADO, "El cliente no aprobó la reparación" + motivo, usuario.id());
        }
        agenda.replanificar();
        var cliente = o.getDispositivo().getCliente().getUsuario();
        boolean aprobo = r.accion() == AccionAprobacion.APROBAR;
        notificador.aTecnicos(TipoNotificacion.ORDEN_RESPUESTA,
                aprobo ? "El cliente aprobó la reparación" : "El cliente no aprobó la reparación",
                cliente.getNombres() + " " + cliente.getApellidos() + (aprobo ? " aprobó continuar con su " : " canceló su ")
                        + TextosNotificacion.equipo(o.getDispositivo()) + " (" + o.getCodigoSeguimiento() + ").",
                "/taller/reparaciones/" + o.getId());
        return aDetalle(o);
    }

    /** El técnico fija las horas de trabajo y la mano de obra (por ejemplo, después del diagnóstico). */
    @Transactional
    public OrdenDetalleResponse ajustarCostos(Long id, AjustarCostosRequest r) {
        if (r.horasEstimadas() == null && r.costoManoObra() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Indica las horas estimadas o el costo de mano de obra");
        }
        OrdenReparacion o = ordenes.findById(id).orElseThrow(OrdenService::noEncontrada);
        if (o.getEstado() == EstadoOrden.ENTREGADO || o.getEstado() == EstadoOrden.CANCELADO) {
            throw new ApiException(HttpStatus.CONFLICT, "No se pueden cambiar los costos de una orden " + o.getEstado());
        }
        if (r.horasEstimadas() != null) {
            o.setHorasEstimadas(r.horasEstimadas().setScale(1, RoundingMode.HALF_UP));
        }
        if (r.costoManoObra() != null) {
            o.setCostoManoObra(r.costoManoObra().setScale(2, RoundingMode.HALF_UP));
        }
        agenda.replanificar();
        return aDetalle(o);
    }

    /** Consulta pública por código: solo datos del equipo y del avance, nada personal. */
    @Transactional(readOnly = true)
    public SeguimientoResponse seguimiento(String codigo) {
        OrdenReparacion o = ordenes.findByCodigoSeguimiento(codigo.trim().toUpperCase())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No encontramos una reparación con ese código"));
        Dispositivo d = o.getDispositivo();
        return new SeguimientoResponse(
                o.getCodigoSeguimiento(), d.getTipo().name(), d.getMarca(), d.getModelo(), o.getEstado(),
                o.getEstado().getGrupo(), o.getEstado().getProgreso(), o.getFechaIngreso(),
                o.getFechaEntregaEstimada(), lineaTiempo(o.getId()));
    }

    // ---- auxiliares ----

    private OrdenReparacion visible(AuthenticatedUser usuario, Long id) {
        OrdenReparacion o = ordenes.findById(id).orElseThrow(OrdenService::noEncontrada);
        if (usuario.rol() == Rol.CLIENTE
                && !o.getDispositivo().getCliente().getUsuario().getId().equals(usuario.id())) {
            throw noEncontrada();
        }
        return o;
    }

    private static String enlaceCliente(OrdenReparacion o) {
        return "/cliente/reparaciones/" + o.getId();
    }

    private void avisarCambioDeEstado(OrdenReparacion o) {
        String equipo = TextosNotificacion.equipo(o.getDispositivo());
        boolean pideAprobacion = o.getEstado() == EstadoOrden.ESPERANDO_APROBACION;
        notificador.aUsuario(o.getDispositivo().getCliente().getUsuario().getId(), TipoNotificacion.ORDEN_ESTADO,
                pideAprobacion ? "Tu reparación necesita tu aprobación" : "Tu reparación cambió de estado",
                pideAprobacion
                        ? "Revisa lo que encontramos en tu " + equipo + " y cuéntanos si continuamos."
                        : "Tu " + equipo + " ahora está " + TextosNotificacion.estado(o.getEstado()) + ".",
                enlaceCliente(o));
    }

    private void registrar(OrdenReparacion orden, EstadoOrden estado, String nota, Long usuarioId) {
        OrdenEstadoHistorial h = new OrdenEstadoHistorial();
        h.setOrden(orden);
        h.setEstado(estado);
        h.setFecha(Instant.now());
        h.setNota(nota == null || nota.isBlank() ? null : nota.trim());
        h.setUsuario(usuarioId == null ? null : usuarios.getReferenceById(usuarioId));
        historial.save(h);
    }

    private String codigoUnico() {
        for (int intento = 0; intento < 10; intento++) {
            String codigo = generador.generar();
            if (!ordenes.existsByCodigoSeguimiento(codigo)) {
                return codigo;
            }
        }
        throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo generar el código de seguimiento");
    }

    private List<PasoLineaTiempo> lineaTiempo(Long ordenId) {
        return historial.findByOrdenIdOrderByFechaAscIdAsc(ordenId).stream()
                .map(h -> new PasoLineaTiempo(h.getEstado(), h.getFecha(), h.getNota()))
                .toList();
    }

    private OrdenDetalleResponse aDetalle(OrdenReparacion o) {
        var usados = materialesOrden.findByOrdenIdOrderByFechaAscIdAsc(o.getId());
        var abonos = pagos.findByOrdenIdOrderByFechaAscIdAsc(o.getId());
        return OrdenDetalleResponse.de(
                aRespuesta(o),
                lineaTiempo(o.getId()),
                usados.stream().map(OrdenMaterialService::aRespuesta).toList(),
                abonos.stream().map(PagosResponse::aRespuesta).toList(),
                fotos.findByOrdenIdOrderByFechaCargaAscIdAsc(o.getId()).stream()
                        .map(FotoOrdenService::aRespuesta).toList(),
                resenas.findByOrdenId(o.getId()).map(ResenaService::aRespuesta).orElse(null));
    }

    /** El total es mano de obra + materiales usados; el saldo descuenta los abonos registrados. */
    private OrdenResponse aRespuesta(OrdenReparacion o) {
        Dispositivo d = o.getDispositivo();
        var usuarioCliente = d.getCliente().getUsuario();
        BigDecimal materiales = CostosOrden.materiales(materialesOrden.findByOrdenIdOrderByFechaAscIdAsc(o.getId()));
        BigDecimal total = o.getCostoManoObra().add(materiales);
        BigDecimal saldo = total.subtract(CostosOrden.pagado(pagos.findByOrdenIdOrderByFechaAscIdAsc(o.getId())));
        return new OrdenResponse(
                o.getId(), o.getCodigoSeguimiento(), DispositivoResponse.de(d),
                usuarioCliente.getNombres() + " " + usuarioCliente.getApellidos(),
                o.getEstado(), o.getEstado().getGrupo(), o.getPrioridad(), o.getFallaReportada(),
                o.getDiagnostico(), o.getHorasEstimadas(), o.getFechaIngreso(), o.getFechaEntregaEstimada(),
                o.getFechaEntrega(), o.getCostoManoObra(), materiales, total, saldo,
                o.getGarantiaDias(), o.getEstado().getProgreso());
    }

    private static ApiException noEncontrada() {
        return new ApiException(HttpStatus.NOT_FOUND, "Orden no encontrada");
    }
}
