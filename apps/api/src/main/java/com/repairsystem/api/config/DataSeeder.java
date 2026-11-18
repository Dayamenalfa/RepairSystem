package com.repairsystem.api.config;

import com.repairsystem.api.domain.Cliente;
import com.repairsystem.api.domain.Dispositivo;
import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.OrdenEstadoHistorial;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.Prioridad;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.TipoDispositivo;
import com.repairsystem.api.domain.Usuario;
import com.repairsystem.api.domain.EstadoUsuario;
import com.repairsystem.api.domain.Verificacion;
import com.repairsystem.api.repository.ClienteRepository;
import com.repairsystem.api.repository.DispositivoRepository;
import com.repairsystem.api.repository.OrdenEstadoHistorialRepository;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.repository.UsuarioRepository;
import com.repairsystem.api.service.CodigoSeguimientoGenerator;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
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
        this.encoder = encoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.usuariosDemo = usuariosDemo;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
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
        orden(portatil, tecnico, "Se apaga solo y se calienta mucho", Prioridad.ALTA, "4", EstadoOrden.EN_REPARACION, 4);
        orden(consola, tecnico, "No lee los discos", Prioridad.NORMAL, "3", EstadoOrden.ESPERANDO_APROBACION, 3);
        orden(celular, tecnico, "La batería dura muy poco", Prioridad.BAJA, "1.5", EstadoOrden.ENTREGADO, 14);
        log.info("Dispositivos y reparaciones de ejemplo creados para cliente@demo.com");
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

    private void orden(Dispositivo dispositivo, Tecnico tecnico, String falla, Prioridad prioridad,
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
