package com.repairsystem.api.config;

import com.repairsystem.api.domain.Cliente;
import com.repairsystem.api.domain.EstadoUsuario;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.Usuario;
import com.repairsystem.api.domain.Verificacion;
import com.repairsystem.api.repository.ClienteRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.repository.UsuarioRepository;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crea el administrador inicial (y, solo en desarrollo, un cliente y un técnico de prueba).
 * Los datos salen de la configuración: no hay contraseñas en el código.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UsuarioRepository usuarios;
    private final ClienteRepository clientes;
    private final TecnicoRepository tecnicos;
    private final PasswordEncoder encoder;
    private final String adminEmail;
    private final String adminPassword;
    private final boolean usuariosDemo;

    public DataSeeder(
            UsuarioRepository usuarios,
            ClienteRepository clientes,
            TecnicoRepository tecnicos,
            PasswordEncoder encoder,
            @Value("${app.seed.admin-email:}") String adminEmail,
            @Value("${app.seed.admin-password:}") String adminPassword,
            @Value("${app.seed.demo-users:false}") boolean usuariosDemo) {
        this.usuarios = usuarios;
        this.clientes = clientes;
        this.tecnicos = tecnicos;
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
        if (usuariosDemo) {
            if (!usuarios.existsByEmail("cliente@demo.com")) {
                Usuario u = crear("Carlos", "Demo", "cliente@demo.com", "Demo1234", Rol.CLIENTE, EstadoUsuario.ACTIVO);
                Cliente c = new Cliente();
                c.setUsuario(u);
                c.setDocumento("1000000001");
                c.setTelefono("3001234567");
                c.setCiudad("Valledupar");
                clientes.save(c);
                log.info("Cliente de prueba creado: cliente@demo.com");
            }
            if (!usuarios.existsByEmail("tecnico@demo.com")) {
                Usuario u = crear("Tomás", "Demo", "tecnico@demo.com", "Demo1234", Rol.TECNICO, EstadoUsuario.ACTIVO);
                Tecnico t = new Tecnico();
                t.setUsuario(u);
                t.setDocumento("1000000002");
                t.setTelefono("3007654321");
                t.setNombreTaller("Taller Demo");
                t.setVerificacion(Verificacion.APROBADO);
                t.setFechaVerificacion(Instant.now());
                tecnicos.save(t);
                log.info("Técnico de prueba creado: tecnico@demo.com");
            }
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
