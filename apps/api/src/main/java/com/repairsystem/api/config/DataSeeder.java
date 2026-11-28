package com.repairsystem.api.config;

import com.repairsystem.api.domain.Cliente;
import com.repairsystem.api.presentation.dto.AuthDtos;
import com.repairsystem.api.domain.ConfiguracionTaller;
import com.repairsystem.api.domain.Conversacion;
import com.repairsystem.api.domain.Mensaje;
import com.repairsystem.api.domain.CategoriaTienda;
import com.repairsystem.api.domain.Dispositivo;
import com.repairsystem.api.domain.EnlaceTienda;
import com.repairsystem.api.domain.EstadoDomicilio;
import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.Material;
import com.repairsystem.api.domain.MaterialOrden;
import com.repairsystem.api.domain.MaterialRequerido;
import com.repairsystem.api.domain.MetodoPago;
import com.repairsystem.api.domain.Noticia;
import com.repairsystem.api.domain.Notificacion;
import com.repairsystem.api.domain.Pago;
import com.repairsystem.api.domain.OrdenEstadoHistorial;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.Prioridad;
import com.repairsystem.api.domain.Resena;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.ServicioCatalogo;
import com.repairsystem.api.domain.SolicitudDomicilio;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.TipoNoticia;
import com.repairsystem.api.domain.TipoDispositivo;
import com.repairsystem.api.domain.TipoDomicilio;
import com.repairsystem.api.domain.TipoNotificacion;
import com.repairsystem.api.domain.Usuario;
import com.repairsystem.api.domain.EstadoUsuario;
import com.repairsystem.api.domain.Verificacion;
import com.repairsystem.api.repository.ClienteRepository;
import com.repairsystem.api.repository.ConfiguracionTallerRepository;
import com.repairsystem.api.repository.ConversacionRepository;
import com.repairsystem.api.repository.MensajeRepository;
import com.repairsystem.api.repository.DispositivoRepository;
import com.repairsystem.api.repository.MaterialOrdenRepository;
import com.repairsystem.api.repository.EnlaceTiendaRepository;
import com.repairsystem.api.repository.MaterialRepository;
import com.repairsystem.api.repository.NoticiaRepository;
import com.repairsystem.api.repository.NotificacionRepository;
import com.repairsystem.api.repository.OrdenEstadoHistorialRepository;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import com.repairsystem.api.repository.PagoRepository;
import com.repairsystem.api.repository.ResenaRepository;
import com.repairsystem.api.repository.ServicioCatalogoRepository;
import com.repairsystem.api.repository.SolicitudDomicilioRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.repository.UsuarioRepository;
import com.repairsystem.api.service.AgendaService;
import com.repairsystem.api.service.CodigoSeguimientoGenerator;
import com.repairsystem.api.service.WhatsAppEnlace;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crea el administrador inicial y, solo en desarrollo, un cliente, un técnico y datos de ejemplo.
 * Los datos salen de la configuración: no hay contraseñas en el código.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final List<EstadoOrden> CADENA = List.of(
            EstadoOrden.RECIBIDO, EstadoOrden.EN_DIAGNOSTICO, EstadoOrden.ESPERANDO_APROBACION,
            EstadoOrden.EN_REPARACION, EstadoOrden.REPARADO, EstadoOrden.ENTREGADO);

    private final UsuarioRepository usuarios;
    private final ClienteRepository clientes;
    private final TecnicoRepository tecnicos;
    private final DispositivoRepository dispositivos;
    private final OrdenReparacionRepository ordenes;
    private final OrdenEstadoHistorialRepository historial;
    private final CodigoSeguimientoGenerator generador;
    private final MaterialRepository materiales;
    private final MaterialOrdenRepository materialesOrden;
    private final PagoRepository pagos;
    private final ConfiguracionTallerRepository configuraciones;
    private final ServicioCatalogoRepository servicios;
    private final ResenaRepository resenas;
    private final SolicitudDomicilioRepository domicilios;
    private final NoticiaRepository noticias;
    private final EnlaceTiendaRepository enlacesTienda;
    private final NotificacionRepository notificaciones;
    private final ConversacionRepository conversaciones;
    private final MensajeRepository mensajes;
    private final AgendaService agenda;
    private final PasswordEncoder encoder;
    private final String adminEmail;
    private final String adminPassword;
    private final boolean usuariosDemo;

    public DataSeeder(
            UsuarioRepository usuarios,
            ClienteRepository clientes,
            TecnicoRepository tecnicos,
            DispositivoRepository dispositivos,
            OrdenReparacionRepository ordenes,
            OrdenEstadoHistorialRepository historial,
            CodigoSeguimientoGenerator generador,
            MaterialRepository materiales,
            MaterialOrdenRepository materialesOrden,
            PagoRepository pagos,
            ConfiguracionTallerRepository configuraciones,
            ServicioCatalogoRepository servicios,
            ResenaRepository resenas,
            SolicitudDomicilioRepository domicilios,
            NoticiaRepository noticias,
            EnlaceTiendaRepository enlacesTienda,
            NotificacionRepository notificaciones,
            ConversacionRepository conversaciones,
            MensajeRepository mensajes,
            AgendaService agenda,
            PasswordEncoder encoder,
            @Value("${app.seed.admin-email:}") String adminEmail,
            @Value("${app.seed.admin-password:}") String adminPassword,
            @Value("${app.seed.demo-users:false}") boolean usuariosDemo) {
        this.usuarios = usuarios;
        this.clientes = clientes;
        this.tecnicos = tecnicos;
        this.dispositivos = dispositivos;
        this.ordenes = ordenes;
        this.historial = historial;
        this.generador = generador;
        this.materiales = materiales;
        this.materialesOrden = materialesOrden;
        this.pagos = pagos;
        this.configuraciones = configuraciones;
        this.servicios = servicios;
        this.resenas = resenas;
        this.domicilios = domicilios;
        this.noticias = noticias;
        this.enlacesTienda = enlacesTienda;
        this.notificaciones = notificaciones;
        this.conversaciones = conversaciones;
        this.mensajes = mensajes;
        this.agenda = agenda;
        this.encoder = encoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.usuariosDemo = usuariosDemo;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!adminEmail.isBlank() && !adminPassword.isBlank() && !adminPassword.matches(AuthDtos.PASSWORD_REGEX)) {
            throw new IllegalStateException("ADMIN_PASSWORD no cumple las reglas: " + AuthDtos.PASSWORD_MENSAJE);
        }
        if (!adminEmail.isBlank() && !adminPassword.isBlank() && !usuarios.existsByEmail(adminEmail)) {
            crear("Administrador", "RepairSystem", adminEmail, adminPassword, Rol.ADMIN, EstadoUsuario.ACTIVO);
            log.info("Administrador inicial creado: {}", adminEmail);
        }
        if (!usuariosDemo) {
            return;
        }
        Cliente cliente = clienteDemo();
        Tecnico tecnico = tecnicoDemo();
        if (ordenes.count() == 0) {
            sembrarOrdenes(cliente, tecnico);
        }
        sembrarTaller(tecnico);
        sembrarComplementos();
        sembrarComunicacion(cliente, tecnico);
        agenda.replanificar();
    }

    /** Una reseña (de la reparación entregada) y una recogida a domicilio pendiente (de la recién recibida). */
    private void sembrarComplementos() {
        List<OrdenReparacion> todas = ordenes.findAll();
        if (resenas.count() == 0) {
            todas.stream().filter(o -> o.getEstado() == EstadoOrden.ENTREGADO).findFirst().ifPresent(o -> {
                Resena r = new Resena();
                r.setOrden(o);
                r.setCliente(o.getDispositivo().getCliente());
                r.setCalificacion((short) 5);
                r.setComentario("Quedó como nuevo y me lo entregaron a tiempo.");
                resenas.save(r);
                log.info("Reseña de ejemplo creada");
            });
        }
        if (domicilios.count() == 0) {
            todas.stream().filter(o -> o.getEstado() == EstadoOrden.RECIBIDO).findFirst().ifPresent(o -> {
                SolicitudDomicilio d = new SolicitudDomicilio();
                d.setOrden(o);
                d.setCliente(o.getDispositivo().getCliente());
                d.setTipo(TipoDomicilio.RECOGIDA);
                d.setEstado(EstadoDomicilio.PENDIENTE);
                d.setDireccion("Calle 15 # 10-20");
                d.setBarrio("Centro");
                d.setReferencias("Frente a la panadería, casa de rejas negras");
                d.setVentanaHoraria("2:00 p. m. a 5:00 p. m.");
                d.setWhatsappUrl(WhatsAppEnlace.url("573001112233",
                        "Hola, solicito una recogida a domicilio. Dirección: Calle 15 # 10-20, barrio Centro."));
                domicilios.save(d);
                log.info("Solicitud de domicilio de ejemplo creada");
            });
        }
    }

    /** Noticias, enlaces de la tienda y avisos de ejemplo para probar la portada, la tienda y la campana. */
    private void sembrarComunicacion(Cliente cliente, Tecnico tecnico) {
        if (noticias.count() == 0) {
            noticia(tecnico, TipoNoticia.PROMOCION, "Revisión gratis de tu consola",
                    "Este mes revisamos tu consola sin costo de diagnóstico. Escríbenos por el chat para agendar.",
                    Instant.now().plus(30, ChronoUnit.DAYS));
            noticia(tecnico, TipoNoticia.AVISO, "Atendemos los sábados",
                    "Desde ahora recibimos equipos los sábados de 8:00 a. m. a 1:00 p. m.", null);
            noticia(tecnico, TipoNoticia.CONSEJO, "Cuida la batería de tu celular",
                    "Evita cargarlo toda la noche y usa el cargador original: la batería te durará mucho más.", null);
            noticia(tecnico, TipoNoticia.NOVEDAD, "Ahora reparamos portátiles",
                    "Ya recibimos portátiles de todas las marcas: limpieza, cambio de pantalla y mejoras de memoria.", null);
            log.info("Noticias de ejemplo creadas");
        }
        if (enlacesTienda.count() == 0) {
            enlace(tecnico, "Samsung", "Galaxy A54", CategoriaTienda.PANTALLAS, "Pantalla para Galaxy A54",
                    "https://listado.mercadolibre.com.co/pantalla-samsung-a54", "Mercado Libre");
            enlace(tecnico, "Samsung", null, CategoriaTienda.BATERIAS, "Batería para celular Samsung",
                    "https://listado.mercadolibre.com.co/bateria-samsung", "Mercado Libre");
            enlace(tecnico, "Samsung", null, CategoriaTienda.CABLES, "Cable USB-C de carga rápida",
                    "https://listado.mercadolibre.com.co/cable-usb-c-samsung", "Mercado Libre");
            enlace(tecnico, "Sony", "PlayStation 5", CategoriaTienda.CONTROLES, "Control DualSense PS5",
                    "https://listado.mercadolibre.com.co/control-ps5", "Mercado Libre");
            enlace(tecnico, "Sony", "PlayStation 5", CategoriaTienda.KITS_LIMPIEZA, "Kit de limpieza para consolas",
                    "https://listado.mercadolibre.com.co/kit-limpieza-consola", "Mercado Libre");
            enlace(tecnico, "Sony", null, CategoriaTienda.CABLES, "Cable HDMI 2.1",
                    "https://listado.mercadolibre.com.co/cable-hdmi-2-1", "Mercado Libre");
            enlace(tecnico, "Lenovo", null, CategoriaTienda.BATERIAS, "Batería para portátil Lenovo",
                    "https://listado.mercadolibre.com.co/bateria-portatil-lenovo", "Mercado Libre");
            enlace(tecnico, "Lenovo", null, CategoriaTienda.OTROS, "Pasta térmica",
                    "https://listado.mercadolibre.com.co/pasta-termica", "Mercado Libre");
            log.info("Enlaces de tienda de ejemplo creados");
        }
        if (notificaciones.count() == 0) {
            aviso(cliente.getUsuario(), TipoNotificacion.ORDEN_ESTADO, "Tu reparación cambió de estado",
                    "Tu equipo ahora está en reparación.", "/cliente/reparaciones", false);
            aviso(cliente.getUsuario(), TipoNotificacion.NOTICIA, "Novedad del taller: Revisión gratis de tu consola",
                    "Este mes revisamos tu consola sin costo de diagnóstico.", "/cliente/inicio", false);
            aviso(cliente.getUsuario(), TipoNotificacion.ORDEN_CREADA, "Recibimos tu equipo",
                    "Tu equipo ya está en el taller.", "/cliente/reparaciones", true);
            aviso(tecnico.getUsuario(), TipoNotificacion.DOMICILIO_NUEVO, "Nueva solicitud de recogida",
                    "Un cliente pidió una recogida a domicilio.", "/taller/domicilios", false);
            aviso(tecnico.getUsuario(), TipoNotificacion.STOCK_BAJO, "Material por agotarse",
                    "Revisa el inventario: hay materiales en alerta.", "/taller/materiales", false);
            log.info("Notificaciones de ejemplo creadas");
        }
        if (conversaciones.count() == 0) {
            Conversacion c = new Conversacion();
            c.setCliente(cliente);
            c.setTecnico(tecnico);
            c = conversaciones.save(c);
            Instant ahora = Instant.now();
            mensaje(c, Rol.TECNICO, "Hola, ya recibimos tu equipo y empezamos el diagnóstico.",
                    ahora.minus(150, ChronoUnit.MINUTES), true);
            mensaje(c, Rol.CLIENTE, "¡Gracias! ¿Más o menos cuánto se demora?",
                    ahora.minus(120, ChronoUnit.MINUTES), true);
            Mensaje ultimo = mensaje(c, Rol.TECNICO, "Si el repuesto llega hoy, mañana queda listo. Te aviso por aquí.",
                    ahora.minus(60, ChronoUnit.MINUTES), false);
            c.setUltimoMensajeFecha(ultimo.getFecha());
            conversaciones.save(c);
            log.info("Conversación de ejemplo creada");
        }
    }

    private Mensaje mensaje(Conversacion conversacion, Rol remitente, String texto, Instant fecha, boolean leido) {
        Mensaje m = new Mensaje();
        m.setConversacion(conversacion);
        m.setRemitenteRol(remitente);
        m.setTexto(texto);
        m.setFecha(fecha);
        m.setLeido(leido);
        return mensajes.save(m);
    }

    private void noticia(Tecnico tecnico, TipoNoticia tipo, String titulo, String texto, Instant vigenteHasta) {
        Noticia n = new Noticia();
        n.setTecnico(tecnico);
        n.setTipo(tipo);
        n.setTitulo(titulo);
        n.setTexto(texto);
        n.setVigenteHasta(vigenteHasta);
        n.setActiva(true);
        noticias.save(n);
    }

    private void enlace(Tecnico tecnico, String marca, String modelo, CategoriaTienda categoria,
                        String nombre, String url, String tienda) {
        EnlaceTienda e = new EnlaceTienda();
        e.setTecnico(tecnico);
        e.setMarca(marca);
        e.setModelo(modelo);
        e.setCategoria(categoria);
        e.setNombre(nombre);
        e.setUrl(url);
        e.setTienda(tienda);
        e.setActivo(true);
        enlacesTienda.save(e);
    }

    private void aviso(Usuario usuario, TipoNotificacion tipo, String titulo, String mensaje, String enlace,
                       boolean leida) {
        Notificacion n = new Notificacion();
        n.setUsuario(usuario);
        n.setTipo(tipo);
        n.setTitulo(titulo);
        n.setMensaje(mensaje);
        n.setEnlaceInterno(enlace);
        n.setLeida(leida);
        notificaciones.save(n);
    }

    /** Configuración de precios y un catálogo de servicios de ejemplo para probar las cotizaciones. */
    private void sembrarTaller(Tecnico tecnico) {
        if (configuraciones.findByTecnicoId(tecnico.getId()).isEmpty()) {
            ConfiguracionTaller c = new ConfiguracionTaller();
            c.setTecnico(tecnico);
            c.setTarifaHora(new BigDecimal("30000.00"));
            c.setMargenPorcentaje(new BigDecimal("20.00"));
            c.setHorasPorDia(new BigDecimal("6.0"));
            c.setDiasLaborales("LUN,MAR,MIE,JUE,VIE");
            c.setHoraInicio(LocalTime.of(8, 0));
            c.setHoraFin(LocalTime.of(17, 0));
            c.setTelefonoWhatsapp("573007654321");
            c.setMensajeriaNombre("Mensajería Demo");
            c.setMensajeriaWhatsapp("573001112233");
            c.setGarantiaDiasPorDefecto(30);
            configuraciones.save(c);
            log.info("Configuración del taller de ejemplo creada");
        }
        if (servicios.count() == 0) {
            Map<String, Material> inventario = materiales.findAll().stream()
                    .collect(Collectors.toMap(Material::getNombre, Function.identity(), (a, b) -> a));
            servicio(tecnico, TipoDispositivo.CELULAR, "Samsung", "Galaxy A54", "Cambio de pantalla", "2",
                    inventario.get("Pantalla Samsung A54"), "1");
            servicio(tecnico, TipoDispositivo.CELULAR, "Samsung", null, "Cambio de batería", "1.5",
                    inventario.get("Batería universal para celular"), "1");
            servicio(tecnico, TipoDispositivo.PORTATIL, "Lenovo", null, "Mantenimiento y cambio de pasta térmica", "2",
                    inventario.get("Pasta térmica"), "1");
            servicio(tecnico, TipoDispositivo.CONSOLA, "Sony", "PlayStation 5", "Limpieza y mantenimiento", "1.5",
                    inventario.get("Kit de limpieza para consolas"), "1");
            log.info("Catálogo de servicios de ejemplo creado");
        }
    }

    private void servicio(Tecnico tecnico, TipoDispositivo tipo, String marca, String modelo, String problema,
                          String horas, Material material, String cantidad) {
        ServicioCatalogo s = new ServicioCatalogo();
        s.setTecnico(tecnico);
        s.setTipoDispositivo(tipo);
        s.setMarca(marca);
        s.setModelo(modelo);
        s.setProblema(problema);
        s.setHorasEstimadas(new BigDecimal(horas));
        s.setActivo(true);
        if (material != null) {
            s.getMateriales().add(new MaterialRequerido(material.getId(), new BigDecimal(cantidad)));
        }
        servicios.save(s);
    }

    private Cliente clienteDemo() {
        Usuario u = usuarios.findByEmail("cliente@demo.com")
                .orElseGet(() -> crear("Carlos", "Demo", "cliente@demo.com", "Demo1234", Rol.CLIENTE, EstadoUsuario.ACTIVO));
        return clientes.findByUsuarioId(u.getId()).orElseGet(() -> {
            Cliente c = new Cliente();
            c.setUsuario(u);
            c.setDocumento("1000000001");
            c.setTelefono("3001234567");
            c.setCiudad("Valledupar");
            log.info("Cliente de prueba creado: cliente@demo.com");
            return clientes.save(c);
        });
    }

    private Tecnico tecnicoDemo() {
        Usuario u = usuarios.findByEmail("tecnico@demo.com")
                .orElseGet(() -> crear("Tomas", "Demo", "tecnico@demo.com", "Demo1234", Rol.TECNICO, EstadoUsuario.ACTIVO));
        return tecnicos.findByUsuarioId(u.getId()).orElseGet(() -> {
            Tecnico t = new Tecnico();
            t.setUsuario(u);
            t.setDocumento("1000000002");
            t.setTelefono("3007654321");
            t.setNombreTaller("Taller Demo");
            t.setVerificacion(Verificacion.APROBADO);
            t.setFechaVerificacion(Instant.now());
            log.info("Técnico de prueba creado: tecnico@demo.com");
            return tecnicos.save(t);
        });
    }

    private void sembrarOrdenes(Cliente cliente, Tecnico tecnico) {
        Dispositivo celular = dispositivo(cliente, TipoDispositivo.CELULAR, "Samsung", "Galaxy A54", "SN-DEMO-0001");
        Dispositivo portatil = dispositivo(cliente, TipoDispositivo.PORTATIL, "Lenovo", "IdeaPad 3", "SN-DEMO-0002");
        Dispositivo consola = dispositivo(cliente, TipoDispositivo.CONSOLA, "Sony", "PlayStation 5", "SN-DEMO-0003");
        orden(celular, tecnico, "La pantalla no responde al tacto", Prioridad.URGENTE, "2.5", EstadoOrden.RECIBIDO, 1);
        OrdenReparacion enReparacion =
                orden(portatil, tecnico, "Se apaga solo y se calienta mucho", Prioridad.ALTA, "4", EstadoOrden.EN_REPARACION, 4);
        orden(consola, tecnico, "No lee los discos", Prioridad.NORMAL, "3", EstadoOrden.ESPERANDO_APROBACION, 3);
        OrdenReparacion entregada =
                orden(celular, tecnico, "La batería dura muy poco", Prioridad.BAJA, "1.5", EstadoOrden.ENTREGADO, 14);
        sembrarInventario(tecnico, enReparacion, entregada);
        log.info("Dispositivos, reparaciones e inventario de ejemplo creados para cliente@demo.com");
    }

    /** Inventario de ejemplo: la batería y el kit de limpieza quedan en alerta de stock. */
    private void sembrarInventario(Tecnico tecnico, OrdenReparacion enReparacion, OrdenReparacion entregada) {
        Material pantalla = material(tecnico, "Pantalla Samsung A54", "Pantallas", "180000", "3", "2");
        Material bateria = material(tecnico, "Batería universal para celular", "Baterías", "35000", "2", "3");
        Material pasta = material(tecnico, "Pasta térmica", "Insumos", "8000", "10", "2");
        material(tecnico, "Kit de limpieza para consolas", "Limpieza", "25000", "2", "2");
        usar(entregada, bateria, "1");
        usar(enReparacion, pasta, "1");
        pago(entregada, "80000", MetodoPago.EFECTIVO, 13);
        pago(enReparacion, "50000", MetodoPago.TRANSFERENCIA, 3);
        log.debug("Material de ejemplo: {}", pantalla.getNombre());
    }

    private Material material(Tecnico tecnico, String nombre, String categoria, String costo, String stock, String minimo) {
        Material m = new Material();
        m.setTecnico(tecnico);
        m.setNombre(nombre);
        m.setCategoria(categoria);
        m.setUnidad("unidad");
        m.setCostoUnitario(new BigDecimal(costo));
        m.setStock(new BigDecimal(stock));
        m.setStockMinimo(new BigDecimal(minimo));
        m.setActivo(true);
        return materiales.save(m);
    }

    private void usar(OrdenReparacion orden, Material material, String cantidad) {
        MaterialOrden uso = new MaterialOrden();
        uso.setOrden(orden);
        uso.setMaterial(material);
        uso.setCantidad(new BigDecimal(cantidad));
        uso.setCostoUnitario(material.getCostoUnitario());
        uso.setFecha(orden.getFechaIngreso().plus(2, ChronoUnit.DAYS));
        materialesOrden.save(uso);
        material.setStock(material.getStock().subtract(uso.getCantidad()));
    }

    private void pago(OrdenReparacion orden, String monto, MetodoPago metodo, int diasAtras) {
        Pago p = new Pago();
        p.setOrden(orden);
        p.setMonto(new BigDecimal(monto));
        p.setMetodo(metodo);
        p.setFecha(Instant.now().minus(diasAtras, ChronoUnit.DAYS));
        pagos.save(p);
    }

    private Dispositivo dispositivo(Cliente cliente, TipoDispositivo tipo, String marca, String modelo, String serial) {
        Dispositivo d = new Dispositivo();
        d.setCliente(cliente);
        d.setTipo(tipo);
        d.setMarca(marca);
        d.setModelo(modelo);
        d.setSerial(serial);
        d.setActivo(true);
        return dispositivos.save(d);
    }

    private OrdenReparacion orden(Dispositivo dispositivo, Tecnico tecnico, String falla, Prioridad prioridad,
                       String horas, EstadoOrden estadoFinal, int diasAtras) {
        int indiceFinal = CADENA.indexOf(estadoFinal);
        Instant ingreso = Instant.now().minus(diasAtras, ChronoUnit.DAYS);
        OrdenReparacion o = new OrdenReparacion();
        o.setCodigoSeguimiento(generador.generar());
        o.setDispositivo(dispositivo);
        o.setTecnico(tecnico);
        o.setFallaReportada(falla);
        o.setEstado(estadoFinal);
        o.setPrioridad(prioridad);
        o.setHorasEstimadas(new BigDecimal(horas));
        o.setCostoManoObra(new BigDecimal(horas).multiply(new BigDecimal("30000")));
        o.setGarantiaDias(30);
        o.setFechaIngreso(ingreso);
        if (estadoFinal == EstadoOrden.ENTREGADO) {
            o.setFechaEntrega(ingreso.plus(indiceFinal, ChronoUnit.DAYS));
        } else {
            o.setFechaEntregaEstimada(ingreso.plus(5, ChronoUnit.DAYS));
        }
        ordenes.save(o);
        for (int i = 0; i <= indiceFinal; i++) {
            OrdenEstadoHistorial h = new OrdenEstadoHistorial();
            h.setOrden(o);
            h.setEstado(CADENA.get(i));
            h.setFecha(ingreso.plus(i, ChronoUnit.DAYS));
            historial.save(h);
        }
        return o;
    }

    private Usuario crear(String nombres, String apellidos, String email, String password, Rol rol, EstadoUsuario estado) {
        Usuario u = new Usuario();
        u.setNombres(nombres);
        u.setApellidos(apellidos);
        u.setEmail(email.trim().toLowerCase());
        u.setPasswordHash(encoder.encode(password));
        u.setRol(rol);
        u.setEstado(estado);
        u.setAceptaTratamientoDatos(true);
        u.setFechaAceptacion(Instant.now());
        return usuarios.save(u);
    }
}
