package com.repairsystem.api.service;

import com.repairsystem.api.domain.Cliente;
import com.repairsystem.api.domain.ConfiguracionTaller;
import com.repairsystem.api.domain.Cotizacion;
import com.repairsystem.api.domain.Dispositivo;
import com.repairsystem.api.domain.EstadoCotizacion;
import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.Material;
import com.repairsystem.api.domain.MaterialRequerido;
import com.repairsystem.api.domain.OrdenEstadoHistorial;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.Prioridad;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.ServicioCatalogo;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.TipoDispositivo;
import com.repairsystem.api.domain.TipoNotificacion;
import com.repairsystem.api.presentation.dto.CotizacionDtos.AccionCotizacion;
import com.repairsystem.api.presentation.dto.CotizacionDtos.AjustarCotizacionRequest;
import com.repairsystem.api.presentation.dto.CotizacionDtos.CotizacionResponse;
import com.repairsystem.api.presentation.dto.CotizacionDtos.CrearCotizacionRequest;
import com.repairsystem.api.presentation.dto.CotizacionDtos.RespuestaCotizacionRequest;
import com.repairsystem.api.presentation.dto.PageResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.ClienteRepository;
import com.repairsystem.api.repository.CotizacionRepository;
import com.repairsystem.api.repository.DispositivoRepository;
import com.repairsystem.api.repository.MaterialRepository;
import com.repairsystem.api.repository.OrdenEstadoHistorialRepository;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import com.repairsystem.api.repository.ServicioCatalogoRepository;
import com.repairsystem.api.repository.UsuarioRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cotizaciones (RF-009). El cliente la solicita; si el catálogo la cubre se cotiza sola con la fórmula
 * {@code (materiales + horas × tarifa) × (1 + margen)}, y si no queda pendiente de revisión del técnico.
 * Solo una cotización aprobada por el cliente genera la orden de reparación.
 */
@Service
public class CotizacionService {

    /** Días que vale una cotización desde que se emite. */
    static final int VIGENCIA_DIAS = 7;

    private static final int LIMITE_FALLA = 500;

    private final CotizacionRepository cotizaciones;
    private final ClienteRepository clientes;
    private final DispositivoRepository dispositivos;
    private final ServicioCatalogoRepository servicios;
    private final MaterialRepository materiales;
    private final OrdenReparacionRepository ordenes;
    private final OrdenEstadoHistorialRepository historial;
    private final UsuarioRepository usuarios;
    private final CodigoSeguimientoGenerator generador;
    private final ConfiguracionService configuracion;
    private final AgendaService agenda;
    private final Notificador notificador;

    public CotizacionService(
            CotizacionRepository cotizaciones,
            ClienteRepository clientes,
            DispositivoRepository dispositivos,
            ServicioCatalogoRepository servicios,
            MaterialRepository materiales,
            OrdenReparacionRepository ordenes,
            OrdenEstadoHistorialRepository historial,
            UsuarioRepository usuarios,
            CodigoSeguimientoGenerator generador,
            ConfiguracionService configuracion,
            AgendaService agenda,
            Notificador notificador) {
        this.cotizaciones = cotizaciones;
        this.clientes = clientes;
        this.dispositivos = dispositivos;
        this.servicios = servicios;
        this.materiales = materiales;
        this.ordenes = ordenes;
        this.historial = historial;
        this.usuarios = usuarios;
        this.generador = generador;
        this.configuracion = configuracion;
        this.agenda = agenda;
        this.notificador = notificador;
    }

    // ---- consultas ----

    @Transactional
    public PageResponse<CotizacionResponse> listar(
            AuthenticatedUser usuario, EstadoCotizacion estado, int page, int size) {
        cotizaciones.vencerAntesDe(Instant.now());
        Pageable paginacion = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<Cotizacion> pagina;
        if (usuario.rol() == Rol.CLIENTE) {
            Long clienteId = clienteDe(usuario).getId();
            pagina = estado == null
                    ? cotizaciones.findByClienteIdOrderByFechaCreacionDescIdDesc(clienteId, paginacion)
                    : cotizaciones.findByClienteIdAndEstadoOrderByFechaCreacionDescIdDesc(clienteId, estado, paginacion);
        } else {
            pagina = estado == null
                    ? cotizaciones.findAllByOrderByFechaCreacionDescIdDesc(paginacion)
                    : cotizaciones.findByEstadoOrderByFechaCreacionDescIdDesc(estado, paginacion);
        }
        return PageResponse.de(pagina, this::aRespuesta);
    }

    @Transactional
    public CotizacionResponse obtener(AuthenticatedUser usuario, Long id) {
        cotizaciones.vencerAntesDe(Instant.now());
        return aRespuesta(visible(usuario, id));
    }

    // ---- solicitud del cliente ----

    @Transactional
    public CotizacionResponse crear(AuthenticatedUser usuario, CrearCotizacionRequest r) {
        Cliente cliente = clienteDe(usuario);

        Dispositivo dispositivo = null;
        TipoDispositivo tipo = r.tipoDispositivo();
        String marca = r.marca();
        String modelo = r.modelo();
        if (r.dispositivoId() != null) {
            dispositivo = dispositivos.findById(r.dispositivoId())
                    .filter(d -> d.isActivo() && d.getCliente().getId().equals(cliente.getId()))
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Dispositivo no encontrado"));
            tipo = dispositivo.getTipo();
            marca = dispositivo.getMarca();
            modelo = dispositivo.getModelo();
        } else if (tipo == null || estaVacio(marca) || estaVacio(modelo)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Indica el dispositivo o su tipo, marca y modelo",
                    List.of("tipoDispositivo, marca y modelo son obligatorios si no envías dispositivoId"));
        }

        ConfiguracionTaller config = configuracion.delTaller();
        Cotizacion c = new Cotizacion();
        c.setCliente(cliente);
        c.setDispositivo(dispositivo);
        c.setTipoDispositivo(tipo);
        c.setMarca(marca.trim());
        c.setModelo(modelo.trim());
        c.setProblema(r.problema().trim());
        c.setDescripcion(estaVacio(r.descripcion()) ? null : r.descripcion().trim());
        c.setMargenPorcentaje(config.getMargenPorcentaje());

        Optional<ServicioCatalogo> servicio = CatalogoMatcher.buscar(
                servicios.findByActivoTrueOrderByMarcaAscModeloAscProblemaAsc(), tipo, marca, modelo, r.problema());
        if (servicio.isPresent()) {
            ServicioCatalogo s = servicio.get();
            c.setServicio(s);
            c.setHorasEstimadas(s.getHorasEstimadas());
            c.setCostoMateriales(costoMateriales(s));
        } else {
            c.setHorasEstimadas(BigDecimal.ZERO);
            c.setCostoMateriales(BigDecimal.ZERO);
        }
        c.setCostoManoObra(BigDecimal.ZERO);
        c.setTotal(BigDecimal.ZERO);

        // Sin servicio en el catálogo, o sin tarifa configurada, no hay precio confiable: lo revisa el técnico.
        boolean sePuedeCotizar = servicio.isPresent() && config.getTarifaHora().signum() > 0;
        if (sePuedeCotizar) {
            var desglose = CotizadorPrecio.calcular(
                    c.getCostoMateriales(), c.getHorasEstimadas(), config.getTarifaHora(), config.getMargenPorcentaje());
            aplicarDesglose(c, desglose);
            emitir(c, config);
        } else {
            c.setEstado(EstadoCotizacion.PENDIENTE_REVISION);
        }
        Cotizacion guardada = cotizaciones.save(c);
        if (guardada.getEstado() == EstadoCotizacion.PENDIENTE_REVISION) {
            var u = cliente.getUsuario();
            notificador.aTecnicos(TipoNotificacion.COTIZACION_REVISION, "Cotización por revisar",
                    u.getNombres() + " " + u.getApellidos() + " pidió cotizar «" + guardada.getProblema() + "» de su "
                            + guardada.getMarca() + " " + guardada.getModelo() + ", que no está en el catálogo.",
                    null);
        }
        return aRespuesta(guardada);
    }

    @Transactional
    public CotizacionResponse responder(AuthenticatedUser usuario, Long id, RespuestaCotizacionRequest r) {
        cotizaciones.vencerAntesDe(Instant.now());
        Cotizacion c = visible(usuario, id);
        if (r.accion() == AccionCotizacion.RECHAZAR) {
            if (c.getEstado() != EstadoCotizacion.COTIZADA && c.getEstado() != EstadoCotizacion.PENDIENTE_REVISION) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "No se puede rechazar una cotización " + c.getEstado());
            }
            c.setEstado(EstadoCotizacion.RECHAZADA);
            return aRespuesta(c);
        }
        return aprobar(usuario, c);
    }

    // ---- cotización manual del técnico ----

    @Transactional
    public CotizacionResponse ajustar(Long id, AjustarCotizacionRequest r) {
        cotizaciones.vencerAntesDe(Instant.now());
        Cotizacion c = cotizaciones.findById(id).orElseThrow(CotizacionService::noEncontrada);
        if (c.getEstado() == EstadoCotizacion.APROBADA || c.getEstado() == EstadoCotizacion.RECHAZADA) {
            throw new ApiException(HttpStatus.CONFLICT, "No se puede ajustar una cotización " + c.getEstado());
        }
        ConfiguracionTaller config = configuracion.delTaller();
        BigDecimal horas = r.horasEstimadas() != null ? r.horasEstimadas() : c.getHorasEstimadas();
        BigDecimal materialesCosto = r.costoMateriales() != null ? r.costoMateriales() : c.getCostoMateriales();
        BigDecimal margen = r.margenPorcentaje() != null ? r.margenPorcentaje() : c.getMargenPorcentaje();
        if (horas.signum() <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Indica las horas estimadas para calcular la fecha de entrega");
        }
        var desglose = r.costoManoObra() != null
                ? CotizadorPrecio.conManoDeObra(materialesCosto, r.costoManoObra(), margen)
                : CotizadorPrecio.calcular(materialesCosto, horas, config.getTarifaHora(), margen);
        if (desglose.total().signum() <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "El total debe ser mayor que 0: configura la tarifa por hora o indica la mano de obra");
        }
        c.setHorasEstimadas(horas);
        aplicarDesglose(c, desglose);
        emitir(c, config);
        return aRespuesta(c);
    }

    // ---- auxiliares ----

    private CotizacionResponse aprobar(AuthenticatedUser usuario, Cotizacion c) {
        if (c.getEstado() == EstadoCotizacion.VENCIDA) {
            throw new ApiException(HttpStatus.CONFLICT, "La cotización venció. Solicita una nueva");
        }
        if (c.getEstado() != EstadoCotizacion.COTIZADA) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Solo se puede aprobar una cotización ya cotizada (estado actual: " + c.getEstado() + ")");
        }
        Tecnico tecnico = configuracion.tecnicoDelTaller();
        ConfiguracionTaller config = configuracion.delTaller();

        Dispositivo dispositivo = c.getDispositivo();
        if (dispositivo == null) {
            dispositivo = new Dispositivo();
            dispositivo.setCliente(c.getCliente());
            dispositivo.setTipo(c.getTipoDispositivo());
            dispositivo.setMarca(c.getMarca());
            dispositivo.setModelo(c.getModelo());
            dispositivo.setActivo(true);
            dispositivo = dispositivos.save(dispositivo);
            c.setDispositivo(dispositivo);
        }

        // La orden hereda el precio aprobado: mano de obra + margen = total - materiales cotizados. Así, a
        // medida que el técnico registra los materiales usados, el total de la orden vuelve al precio aprobado.
        BigDecimal manoObra = c.getTotal().subtract(c.getCostoMateriales()).max(BigDecimal.ZERO);

        OrdenReparacion o = new OrdenReparacion();
        o.setCodigoSeguimiento(generador.generarUnico(ordenes::existsByCodigoSeguimiento));
        o.setDispositivo(dispositivo);
        o.setTecnico(tecnico);
        o.setCotizacionId(c.getId());
        o.setFallaReportada(describirFalla(c));
        o.setEstado(EstadoOrden.RECIBIDO);
        o.setPrioridad(Prioridad.NORMAL);
        o.setHorasEstimadas(c.getHorasEstimadas());
        o.setFechaEntregaEstimada(c.getFechaEntregaEstimada());
        o.setCostoManoObra(manoObra);
        o.setGarantiaDias(config.getGarantiaDiasPorDefecto());
        ordenes.save(o);
        agenda.replanificar();

        OrdenEstadoHistorial h = new OrdenEstadoHistorial();
        h.setOrden(o);
        h.setEstado(EstadoOrden.RECIBIDO);
        h.setFecha(Instant.now());
        h.setNota("Orden creada con la cotización #" + c.getId() + " aprobada por el cliente. Falta entregar el equipo en el taller.");
        h.setUsuario(usuarios.getReferenceById(usuario.id()));
        historial.save(h);

        c.setEstado(EstadoCotizacion.APROBADA);
        var u = c.getCliente().getUsuario();
        notificador.aTecnicos(TipoNotificacion.COTIZACION_APROBADA, "Cotización aprobada",
                u.getNombres() + " " + u.getApellidos() + " aprobó la cotización de su " + c.getMarca() + " "
                        + c.getModelo() + ". Se creó la reparación " + o.getCodigoSeguimiento() + ".",
                "/taller/reparaciones/" + o.getId());
        return CotizacionResponse.de(c, o.getId(), o.getCodigoSeguimiento());
    }

    /** Fija vigencia y fecha de entrega, y deja la cotización lista para que el cliente responda. */
    private void emitir(Cotizacion c, ConfiguracionTaller config) {
        Instant ahora = Instant.now();
        c.setEstado(EstadoCotizacion.COTIZADA);
        c.setVigenteHasta(ahora.plus(VIGENCIA_DIAS, ChronoUnit.DAYS));
        c.setFechaEntregaEstimada(agenda.fechaParaNuevoTrabajo(config, c.getHorasEstimadas(), ahora));
    }

    private BigDecimal costoMateriales(ServicioCatalogo s) {
        List<Long> ids = s.getMateriales().stream().map(MaterialRequerido::getMaterialId).toList();
        Map<Long, Material> inventario = materiales.findAllById(ids).stream()
                .collect(Collectors.toMap(Material::getId, Function.identity()));
        return CostosServicio.materiales(s.getMateriales(), inventario);
    }

    private static void aplicarDesglose(Cotizacion c, CotizadorPrecio.Desglose d) {
        c.setCostoMateriales(d.costoMateriales());
        c.setCostoManoObra(d.costoManoObra());
        c.setMargenPorcentaje(d.margenPorcentaje());
        c.setTotal(d.total());
    }

    private static String describirFalla(Cotizacion c) {
        String texto = estaVacio(c.getDescripcion()) ? c.getProblema() : c.getProblema() + ". " + c.getDescripcion();
        return texto.length() <= LIMITE_FALLA ? texto : texto.substring(0, LIMITE_FALLA);
    }

    private CotizacionResponse aRespuesta(Cotizacion c) {
        if (c.getEstado() == EstadoCotizacion.APROBADA) {
            Optional<OrdenReparacion> orden = ordenes.findByCotizacionId(c.getId());
            return CotizacionResponse.de(c, orden.map(OrdenReparacion::getId).orElse(null),
                    orden.map(OrdenReparacion::getCodigoSeguimiento).orElse(null));
        }
        return CotizacionResponse.de(c, null, null);
    }

    /** El cliente solo ve las suyas; para las ajenas responde 404 y no 403 para no revelar que existen. */
    private Cotizacion visible(AuthenticatedUser usuario, Long id) {
        Cotizacion c = cotizaciones.findById(id).orElseThrow(CotizacionService::noEncontrada);
        if (usuario.rol() == Rol.CLIENTE && !c.getCliente().getUsuario().getId().equals(usuario.id())) {
            throw noEncontrada();
        }
        return c;
    }

    private Cliente clienteDe(AuthenticatedUser usuario) {
        return clientes.findByUsuarioId(usuario.id())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Tu usuario no tiene perfil de cliente"));
    }

    private static boolean estaVacio(String texto) {
        return texto == null || texto.isBlank();
    }

    private static ApiException noEncontrada() {
        return new ApiException(HttpStatus.NOT_FOUND, "Cotización no encontrada");
    }
}
