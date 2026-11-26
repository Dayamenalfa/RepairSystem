package com.repairsystem.api.service;

import com.repairsystem.api.domain.CodigoRecuperacion;
import com.repairsystem.api.domain.EstadoCodigo;
import com.repairsystem.api.domain.EstadoUsuario;
import com.repairsystem.api.domain.Usuario;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.CodigoRecuperacionRepository;
import com.repairsystem.api.repository.UsuarioRepository;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Recuperación de contraseña en tres pasos (RF-004): pedir el código por correo, verificarlo y fijar la
 * contraseña nueva. Ninguna respuesta revela si un correo existe.
 */
@Service
public class RecuperacionService {

    static final Duration VIGENCIA_CODIGO = Duration.ofMinutes(15);
    static final Duration ESPERA_ENTRE_CODIGOS = Duration.ofSeconds(60);
    static final int MAX_INTENTOS = 5;

    private static final SecureRandom AZAR = new SecureRandom();

    private final UsuarioRepository usuarios;
    private final CodigoRecuperacionRepository codigos;
    private final PasswordEncoder encoder;
    private final TokenRestablecimiento tokens;
    private final CorreoSender correo;
    private final Clock reloj;

    @Autowired
    public RecuperacionService(
            UsuarioRepository usuarios, CodigoRecuperacionRepository codigos, PasswordEncoder encoder,
            TokenRestablecimiento tokens, CorreoSender correo) {
        this(usuarios, codigos, encoder, tokens, correo, Clock.systemUTC());
    }

    RecuperacionService(
            UsuarioRepository usuarios, CodigoRecuperacionRepository codigos, PasswordEncoder encoder,
            TokenRestablecimiento tokens, CorreoSender correo, Clock reloj) {
        this.usuarios = usuarios;
        this.codigos = codigos;
        this.encoder = encoder;
        this.tokens = tokens;
        this.correo = correo;
        this.reloj = reloj;
    }

    /** Paso 1. Si la cuenta existe y está activa, envía un código nuevo; si no, no hace nada (sin avisarlo). */
    @Transactional
    public void solicitar(String emailCrudo) {
        Usuario usuario = usuarios.findByEmail(AuthService.normalizar(emailCrudo))
                .filter(u -> u.getEstado() == EstadoUsuario.ACTIVO)
                .orElse(null);
        String codigo = nuevoCodigo();
        // Se calcula siempre para que responder tarde lo mismo exista o no la cuenta.
        String hash = encoder.encode(codigo);
        if (usuario == null) {
            return;
        }
        Instant ahora = reloj.instant();
        Optional<CodigoRecuperacion> ultimo = codigos.findFirstByUsuarioIdOrderByIdDesc(usuario.getId());
        if (ultimo.isPresent() && ultimo.get().getFechaCreacion().plus(ESPERA_ENTRE_CODIGOS).isAfter(ahora)) {
            return;
        }
        expirarPendientes(usuario.getId());

        CodigoRecuperacion nuevo = new CodigoRecuperacion();
        nuevo.setUsuario(usuario);
        nuevo.setCodigoHash(hash);
        nuevo.setEstado(EstadoCodigo.PENDIENTE);
        nuevo.setFechaCreacion(ahora);
        nuevo.setFechaExpiracion(ahora.plus(VIGENCIA_CODIGO));
        codigos.save(nuevo);

        correo.enviar(usuario.getEmail(), "Tu código para recuperar la contraseña",
                "Hola " + usuario.getNombres() + ",\n\n"
                        + "Tu código de recuperación es: " + codigo + "\n\n"
                        + "Vence en " + VIGENCIA_CODIGO.toMinutes() + " minutos. Si no lo pediste, ignora este mensaje: "
                        + "tu contraseña sigue igual.\n\nRepairSystem");
    }

    /**
     * Paso 2. Comprueba el código y entrega el comprobante temporal. Los intentos fallidos se guardan aunque la
     * petición termine en error; con {@value #MAX_INTENTOS} fallos el código deja de servir.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public String verificar(String emailCrudo, String codigoIngresado) {
        Usuario usuario = usuarios.findByEmail(AuthService.normalizar(emailCrudo))
                .orElseThrow(RecuperacionService::codigoInvalido);
        CodigoRecuperacion codigo = codigos
                .findFirstByUsuarioIdAndEstadoOrderByIdDesc(usuario.getId(), EstadoCodigo.PENDIENTE)
                .orElseThrow(RecuperacionService::codigoInvalido);
        Instant ahora = reloj.instant();
        if (!codigo.getFechaExpiracion().isAfter(ahora)) {
            codigo.setEstado(EstadoCodigo.EXPIRADO);
            throw codigoInvalido();
        }
        if (!encoder.matches(codigoIngresado.trim(), codigo.getCodigoHash())) {
            codigo.setIntentos(codigo.getIntentos() + 1);
            if (codigo.getIntentos() >= MAX_INTENTOS) {
                codigo.setEstado(EstadoCodigo.EXPIRADO);
            }
            throw codigoInvalido();
        }
        return tokens.emitirRestablecimiento(usuario.getId(), codigo.getId());
    }

    /** Paso 3. Cambia la contraseña con el comprobante del paso 2. El código se gasta: sirve una sola vez. */
    @Transactional
    public void restablecer(String token, String nuevaPassword) {
        TokenRestablecimiento.Datos datos = tokens.validarRestablecimiento(token)
                .orElseThrow(RecuperacionService::comprobanteInvalido);
        Instant ahora = reloj.instant();
        CodigoRecuperacion codigo = codigos.findById(datos.codigoId())
                .filter(c -> c.getUsuario().getId().equals(datos.usuarioId()))
                .filter(c -> c.getEstado() == EstadoCodigo.PENDIENTE && c.getFechaExpiracion().isAfter(ahora))
                .orElseThrow(RecuperacionService::comprobanteInvalido);
        Usuario usuario = codigo.getUsuario();
        if (usuario.getEstado() != EstadoUsuario.ACTIVO) {
            throw comprobanteInvalido();
        }
        usuario.setPasswordHash(encoder.encode(nuevaPassword));
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        codigo.setEstado(EstadoCodigo.USADO);
        codigo.setFechaUso(ahora);
        expirarPendientes(usuario.getId());

        correo.enviar(usuario.getEmail(), "Tu contraseña fue cambiada",
                "Hola " + usuario.getNombres() + ",\n\nTu contraseña de RepairSystem acaba de cambiar. "
                        + "Si no fuiste tú, recupérala de nuevo y avísale al taller.\n\nRepairSystem");
    }

    // ---- auxiliares ----

    private void expirarPendientes(Long usuarioId) {
        List<CodigoRecuperacion> pendientes = codigos.findByUsuarioIdAndEstado(usuarioId, EstadoCodigo.PENDIENTE);
        for (CodigoRecuperacion c : pendientes) {
            c.setEstado(EstadoCodigo.EXPIRADO);
        }
    }

    private static String nuevoCodigo() {
        return String.format("%06d", AZAR.nextInt(1_000_000));
    }

    private static ApiException codigoInvalido() {
        return new ApiException(HttpStatus.BAD_REQUEST, "El código es incorrecto o ya venció. Pide uno nuevo");
    }

    private static ApiException comprobanteInvalido() {
        return new ApiException(HttpStatus.BAD_REQUEST, "El permiso para cambiar la contraseña venció. Empieza de nuevo");
    }
}
