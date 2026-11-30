package com.repairsystem.api.service;

import com.repairsystem.api.domain.Cliente;
import com.repairsystem.api.domain.ConfiguracionTaller;
import com.repairsystem.api.domain.EstadoDomicilio;
import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.SolicitudDomicilio;
import com.repairsystem.api.domain.TipoDomicilio;
import com.repairsystem.api.domain.TipoNotificacion;
import com.repairsystem.api.presentation.dto.DomicilioDtos.CambiarEstadoDomicilioRequest;
import com.repairsystem.api.presentation.dto.DomicilioDtos.CrearDomicilioRequest;
import com.repairsystem.api.presentation.dto.DomicilioDtos.DomicilioResponse;
import com.repairsystem.api.presentation.dto.PageResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.ClienteRepository;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import com.repairsystem.api.repository.SolicitudDomicilioRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Recogida y entrega a domicilio por una mensajería local, contactada con un enlace wa.me (RF-010, D-07). */
@Service
public class DomicilioService {

    private final SolicitudDomicilioRepository domicilios;
    private final ClienteRepository clientes;
    private final OrdenReparacionRepository ordenes;
    private final ConfiguracionService configuracion;
    private final Notificador notificador;

    public DomicilioService(
            SolicitudDomicilioRepository domicilios, ClienteRepository clientes,
            OrdenReparacionRepository ordenes, ConfiguracionService configuracion, Notificador notificador) {
        this.domicilios = domicilios;
        this.clientes = clientes;
        this.ordenes = ordenes;
        this.configuracion = configuracion;
        this.notificador = notificador;
    }

    @Transactional
    public DomicilioResponse crear(AuthenticatedUser usuario, CrearDomicilioRequest r) {
        Cliente cliente = clienteDe(usuario);
        if (r.fechaPreferida() != null && r.fechaPreferida().isBefore(hoy())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La fecha preferida no puede ser anterior a hoy");
        }
        OrdenReparacion orden = r.ordenId() == null ? null : ordenDelCliente(r.ordenId(), cliente);
        validarOrden(r.tipo(), orden);
        if (orden != null && domicilios.existsByOrdenIdAndTipoAndEstadoIn(
                orden.getId(), r.tipo(), EstadoDomicilio.ACTIVOS)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Ya tienes una solicitud de " + nombre(r.tipo()) + " activa para esa reparación");
        }
        ConfiguracionTaller config = configuracion.delTaller();
        String destino = destinoWhatsApp(config);

        SolicitudDomicilio s = new SolicitudDomicilio();
        s.setCliente(cliente);
        s.setOrden(orden);
        s.setTipo(r.tipo());
        s.setDireccion(r.direccion().trim());
        s.setBarrio(vacioANulo(r.barrio()));
        s.setReferencias(vacioANulo(r.referencias()));
        s.setVentanaHoraria(vacioANulo(r.ventanaHoraria()));
        s.setFechaPreferida(r.fechaPreferida());
        s.setEstado(EstadoDomicilio.PENDIENTE);
        s = domicilios.save(s);
        // El número de la solicitud solo existe después de guardar, y va dentro del mensaje.
        s.setWhatsappUrl(WhatsAppEnlace.url(destino, mensaje(s, cliente, config.getTecnico().getDireccionTaller())));
        var u = cliente.getUsuario();
        notificador.aTecnicos(TipoNotificacion.DOMICILIO_NUEVO, "Nueva solicitud de " + nombre(s.getTipo()),
                u.getNombres() + " " + u.getApellidos() + " pidió una " + nombre(s.getTipo()) + " a domicilio en "
                        + s.getDireccion() + ".",
                "/taller/domicilios");
        return DomicilioResponse.de(s);
    }

    @Transactional(readOnly = true)
    public PageResponse<DomicilioResponse> listar(AuthenticatedUser usuario, EstadoDomicilio estado, int page, int size) {
        Pageable paginacion = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<SolicitudDomicilio> resultado;
        if (usuario.rol() == Rol.CLIENTE) {
            Long clienteId = clienteDe(usuario).getId();
            resultado = estado == null
                    ? domicilios.findByClienteIdOrderByFechaCreacionDescIdDesc(clienteId, paginacion)
                    : domicilios.findByClienteIdAndEstadoOrderByFechaCreacionDescIdDesc(clienteId, estado, paginacion);
        } else {
            resultado = estado == null
                    ? domicilios.findAllByOrderByFechaCreacionDescIdDesc(paginacion)
                    : domicilios.findByEstadoOrderByFechaCreacionDescIdDesc(estado, paginacion);
        }
        return PageResponse.de(resultado, DomicilioResponse::de);
    }

    @Transactional
    public DomicilioResponse cambiarEstado(AuthenticatedUser usuario, Long id, CambiarEstadoDomicilioRequest r) {
        SolicitudDomicilio s = domicilios.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Solicitud de domicilio no encontrada"));
        if (usuario.rol() == Rol.CLIENTE) {
            if (!s.getCliente().getUsuario().getId().equals(usuario.id())) {
                throw new ApiException(HttpStatus.NOT_FOUND, "Solicitud de domicilio no encontrada");
            }
            cancelar(s, r);
            var u = s.getCliente().getUsuario();
            notificador.aTecnicos(TipoNotificacion.DOMICILIO_ESTADO, "Solicitud de domicilio cancelada",
                    u.getNombres() + " " + u.getApellidos() + " canceló su " + nombre(s.getTipo()) + ". Motivo: "
                            + s.getMotivoCancelacion(),
                    "/taller/domicilios");
        } else {
            avanzar(s, r.estado());
            notificador.aUsuario(s.getCliente().getUsuario().getId(), TipoNotificacion.DOMICILIO_ESTADO,
                    "Tu " + nombre(s.getTipo()) + " a domicilio avanzó",
                    "Tu solicitud de " + nombre(s.getTipo()) + " ahora está " + etiqueta(s.getEstado()) + ".",
                    "/cliente/domicilio");
        }
        return DomicilioResponse.de(s);
    }

    // ---- reglas de cambio de estado ----

    private void cancelar(SolicitudDomicilio s, CambiarEstadoDomicilioRequest r) {
        if (r.estado() != EstadoDomicilio.CANCELADA) {
            throw new ApiException(HttpStatus.FORBIDDEN, "El cliente solo puede cancelar la solicitud");
        }
        if (!s.getEstado().estaActivo()) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "No se puede cancelar una solicitud en estado " + s.getEstado());
        }
        if (r.motivo() == null || r.motivo().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cuéntanos el motivo de la cancelación");
        }
        s.setEstado(EstadoDomicilio.CANCELADA);
        s.setMotivoCancelacion(r.motivo().trim());
    }

    /** PENDIENTE → CONFIRMADA → RECOGIDA (si era una recogida) o ENTREGADA (si era una entrega). */
    private void avanzar(SolicitudDomicilio s, EstadoDomicilio destino) {
        boolean valido = switch (destino) {
            case CONFIRMADA -> s.getEstado() == EstadoDomicilio.PENDIENTE;
            case RECOGIDA -> s.getEstado() == EstadoDomicilio.CONFIRMADA && s.getTipo() == TipoDomicilio.RECOGIDA;
            case ENTREGADA -> s.getEstado() == EstadoDomicilio.CONFIRMADA && s.getTipo() == TipoDomicilio.ENTREGA;
            case PENDIENTE, CANCELADA -> false;
        };
        if (!valido) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "No se puede pasar de " + s.getEstado() + " a " + destino + " en una " + nombre(s.getTipo()));
        }
        s.setEstado(destino);
    }

    // ---- auxiliares ----

    /** Una entrega solo se pide con el equipo reparado; una recogida, antes de que el taller lo tenga. */
    private static void validarOrden(TipoDomicilio tipo, OrdenReparacion orden) {
        if (tipo == TipoDomicilio.ENTREGA) {
            if (orden == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Indica la reparación que quieres que te entreguen");
            }
            if (orden.getEstado() != EstadoOrden.REPARADO) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "La entrega a domicilio se pide cuando el equipo ya está reparado");
            }
        } else if (orden != null && orden.getEstado() != EstadoOrden.RECIBIDO) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "La recogida solo aplica mientras el taller todavía no tiene el equipo");
        }
    }

    private String destinoWhatsApp(ConfiguracionTaller config) {
        String mensajeria = WhatsAppEnlace.soloDigitos(config.getMensajeriaWhatsapp());
        if (mensajeria != null) {
            return mensajeria;
        }
        String taller = WhatsAppEnlace.soloDigitos(config.getTelefonoWhatsapp());
        if (taller != null) {
            return taller;
        }
        throw new ApiException(HttpStatus.CONFLICT, "El taller aún no configuró un WhatsApp para los domicilios");
    }

    private static String mensaje(SolicitudDomicilio s, Cliente cliente, String direccionTaller) {
        var usuario = cliente.getUsuario();
        StringBuilder m = new StringBuilder("Hola, soy ")
                .append(usuario.getNombres()).append(' ').append(usuario.getApellidos());
        if (cliente.getTelefono() != null && !cliente.getTelefono().isBlank()) {
            m.append(" (").append(cliente.getTelefono()).append(')');
        }
        m.append(". Solicito una ").append(nombre(s.getTipo())).append(" a domicilio");
        if (s.getOrden() != null) {
            var d = s.getOrden().getDispositivo();
            m.append(" de mi ").append(d.getMarca()).append(' ').append(d.getModelo())
                    .append(" (código ").append(s.getOrden().getCodigoSeguimiento()).append(')');
        }
        m.append('.');
        String domicilio = s.getDireccion() + (s.getBarrio() != null ? ", barrio " + s.getBarrio() : "");
        String taller = vacioANulo(direccionTaller);
        // La mensajería necesita las dos puntas del viaje: de dónde recoge y a dónde lleva.
        if (s.getTipo() == TipoDomicilio.RECOGIDA) {
            m.append("\nRecoger en: ").append(domicilio);
            if (taller != null) {
                m.append("\nLlevar al taller: ").append(taller);
            }
        } else {
            if (taller != null) {
                m.append("\nRecoger en el taller: ").append(taller);
            }
            m.append("\nEntregar en: ").append(domicilio);
        }
        if (s.getReferencias() != null) {
            m.append("\nReferencias: ").append(s.getReferencias());
        }
        if (s.getFechaPreferida() != null) {
            m.append("\nFecha preferida: ")
                    .append(s.getFechaPreferida().format(DateTimeFormatter.ofPattern("d 'de' MMMM", Locale.of("es", "CO"))));
        }
        if (s.getVentanaHoraria() != null) {
            m.append("\nHorario: ").append(s.getVentanaHoraria());
        }
        return m.append("\nSolicitud #").append(s.getId()).toString();
    }

    private Cliente clienteDe(AuthenticatedUser usuario) {
        return clientes.findByUsuarioId(usuario.id())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Tu usuario no tiene perfil de cliente"));
    }

    private OrdenReparacion ordenDelCliente(Long ordenId, Cliente cliente) {
        OrdenReparacion o = ordenes.findById(ordenId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Orden no encontrada"));
        if (!o.getDispositivo().getCliente().getId().equals(cliente.getId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Orden no encontrada");
        }
        return o;
    }

    private static LocalDate hoy() {
        return LocalDate.now(PlanificadorEntrega.ZONA);
    }

    private static String etiqueta(EstadoDomicilio estado) {
        return switch (estado) {
            case PENDIENTE -> "pendiente";
            case CONFIRMADA -> "confirmada";
            case RECOGIDA -> "recogida: ya tenemos tu equipo";
            case ENTREGADA -> "entregada";
            case CANCELADA -> "cancelada";
        };
    }

    private static String nombre(TipoDomicilio tipo) {
        return tipo == TipoDomicilio.RECOGIDA ? "recogida" : "entrega";
    }

    private static String vacioANulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
