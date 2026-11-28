package com.repairsystem.api.service;

import com.repairsystem.api.domain.CertificadoTecnico;
import com.repairsystem.api.domain.Cliente;
import com.repairsystem.api.domain.EstadoUsuario;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.Usuario;
import com.repairsystem.api.domain.Verificacion;
import com.repairsystem.api.presentation.dto.AuthDtos.LoginRequest;
import com.repairsystem.api.presentation.dto.AuthDtos.LoginResponse;
import com.repairsystem.api.presentation.dto.AuthDtos.RegistroClienteRequest;
import com.repairsystem.api.presentation.dto.AuthDtos.RegistroTecnicoRequest;
import com.repairsystem.api.presentation.dto.AuthDtos.UsuarioResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.CertificadoTecnicoRepository;
import com.repairsystem.api.repository.ClienteRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.repository.UsuarioRepository;
import com.repairsystem.api.security.JwtService;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AuthService {

    private static final int MAX_INTENTOS = 5;
    private static final Duration BLOQUEO = Duration.ofMinutes(30);

    private final UsuarioRepository usuarios;
    private final ClienteRepository clientes;
    private final TecnicoRepository tecnicos;
    private final CertificadoTecnicoRepository certificados;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final FileStorageService almacenamiento;
    /** Hash de relleno: así el login tarda lo mismo si el correo no existe y no delata qué cuentas hay. */
    private final String hashDeRelleno;

    public AuthService(
            UsuarioRepository usuarios,
            ClienteRepository clientes,
            TecnicoRepository tecnicos,
            CertificadoTecnicoRepository certificados,
            PasswordEncoder encoder,
            JwtService jwt,
            FileStorageService almacenamiento) {
        this.usuarios = usuarios;
        this.clientes = clientes;
        this.tecnicos = tecnicos;
        this.certificados = certificados;
        this.encoder = encoder;
        this.jwt = jwt;
        this.almacenamiento = almacenamiento;
        this.hashDeRelleno = encoder.encode("relleno-para-igualar-tiempos");
    }

    /** Los intentos fallidos se guardan aunque la petición termine con error (noRollbackFor). */
    @Transactional(noRollbackFor = ApiException.class)
    public LoginResponse login(LoginRequest peticion) {
        Usuario usuario = usuarios.findByEmail(normalizar(peticion.email())).orElse(null);
        if (usuario == null) {
            encoder.matches(peticion.password(), hashDeRelleno);
            throw credencialesInvalidas();
        }
        Instant ahora = Instant.now();

        if (usuario.getBloqueadoHasta() != null && usuario.getBloqueadoHasta().isAfter(ahora)) {
            throw new ApiException(HttpStatus.FORBIDDEN,
                    "Cuenta bloqueada temporalmente por intentos fallidos. Intenta de nuevo más tarde");
        }
        if (!encoder.matches(peticion.password(), usuario.getPasswordHash())) {
            int intentos = usuario.getIntentosFallidos() + 1;
            if (intentos >= MAX_INTENTOS) {
                usuario.setBloqueadoHasta(ahora.plus(BLOQUEO));
                intentos = 0;
            }
            usuario.setIntentosFallidos(intentos);
            throw credencialesInvalidas();
        }
        switch (usuario.getEstado()) {
            case PENDIENTE -> throw new ApiException(HttpStatus.FORBIDDEN,
                    "Tu cuenta está pendiente de verificación por nuestro equipo");
            case RECHAZADO -> throw new ApiException(HttpStatus.FORBIDDEN,
                    "Tu solicitud de registro fue rechazada");
            case INACTIVO, BLOQUEADO -> throw new ApiException(HttpStatus.FORBIDDEN,
                    "Tu cuenta está inactiva o bloqueada. Contacta al administrador");
            case ACTIVO -> { }
        }
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        usuario.setUltimoAcceso(ahora);
        String token = jwt.generarToken(usuario.getId(), usuario.getEmail(), usuario.getRol());
        return new LoginResponse(token, jwt.expiraEnSegundos(), UsuarioResponse.de(usuario));
    }

    @Transactional
    public UsuarioResponse registrarCliente(RegistroClienteRequest r) {
        String email = normalizar(r.email());
        validarDuplicados(email);
        if (clientes.existsByDocumento(r.documento())) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe un cliente con ese documento");
        }
        Usuario usuario = nuevoUsuario(r.nombres(), r.apellidos(), email, r.password(), Rol.CLIENTE, EstadoUsuario.ACTIVO);
        usuarios.save(usuario);

        Cliente cliente = new Cliente();
        cliente.setUsuario(usuario);
        cliente.setDocumento(r.documento());
        cliente.setTelefono(r.telefono());
        cliente.setDireccion(r.direccion());
        cliente.setCiudad(r.ciudad());
        clientes.save(cliente);
        return UsuarioResponse.de(usuario);
    }

    @Transactional
    public UsuarioResponse registrarTecnico(RegistroTecnicoRequest r, MultipartFile certificado) {
        String email = normalizar(r.email());
        validarDuplicados(email);
        if (tecnicos.existsByDocumento(r.documento())) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe un técnico con ese documento");
        }
        var archivo = almacenamiento.guardarCertificado(certificado);

        Usuario usuario = nuevoUsuario(r.nombres(), r.apellidos(), email, r.password(), Rol.TECNICO, EstadoUsuario.PENDIENTE);
        usuarios.save(usuario);

        Tecnico tecnico = new Tecnico();
        tecnico.setUsuario(usuario);
        tecnico.setDocumento(r.documento());
        tecnico.setTelefono(r.telefono());
        tecnico.setEspecialidad(r.especialidad());
        tecnico.setNombreTaller(r.nombreTaller());
        tecnico.setDireccionTaller(r.direccionTaller());
        tecnico.setVerificacion(Verificacion.PENDIENTE);
        tecnicos.save(tecnico);

        CertificadoTecnico cert = new CertificadoTecnico();
        cert.setTecnico(tecnico);
        cert.setNombreArchivo(archivo.nombreOriginal());
        cert.setTipoArchivo(archivo.tipo());
        cert.setRuta(archivo.ruta());
        certificados.save(cert);
        return UsuarioResponse.de(usuario);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse perfil(Long usuarioId) {
        return usuarios.findById(usuarioId)
                .map(UsuarioResponse::de)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    public static String normalizar(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void validarDuplicados(String email) {
        if (usuarios.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo");
        }
    }

    private Usuario nuevoUsuario(
            String nombres, String apellidos, String email, String password, Rol rol, EstadoUsuario estado) {
        Usuario u = new Usuario();
        u.setNombres(nombres.trim());
        u.setApellidos(apellidos.trim());
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(password));
        u.setRol(rol);
        u.setEstado(estado);
        u.setAceptaTratamientoDatos(true);
        u.setFechaAceptacion(Instant.now());
        return u;
    }

    private static ApiException credencialesInvalidas() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");
    }
}
