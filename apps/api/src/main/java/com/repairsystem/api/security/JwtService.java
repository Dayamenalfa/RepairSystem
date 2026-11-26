package com.repairsystem.api.security;

import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.service.TokenRestablecimiento;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService implements TokenRestablecimiento {

    private static final String TIPO_RESTABLECER = "RESTABLECER";
    private static final long MINUTOS_RESTABLECER = 10;

    private final SecretKey key;
    private final long expirationMinutes;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-minutes}") long expirationMinutes) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret debe tener al menos 32 caracteres");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.expirationMinutes = expirationMinutes;
    }

    public String generarToken(Long userId, String email, Rol rol) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .subject(email)
                .claim("rol", rol.name())
                .claim("userId", userId)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(expirationMinutes, ChronoUnit.MINUTES)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /** Comprobante de 10 minutos para cambiar la contraseña. No lleva rol, así que no sirve como sesión. */
    @Override
    public String emitirRestablecimiento(Long usuarioId, Long codigoId) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .subject("restablecer-password")
                .claim("tipo", TIPO_RESTABLECER)
                .claim("userId", usuarioId)
                .claim("codigoId", codigoId)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(MINUTOS_RESTABLECER, ChronoUnit.MINUTES)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    @Override
    public Optional<Datos> validarRestablecimiento(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            if (!TIPO_RESTABLECER.equals(claims.get("tipo", String.class))) {
                return Optional.empty();
            }
            return Optional.of(new Datos(
                    ((Number) claims.get("userId")).longValue(), ((Number) claims.get("codigoId")).longValue()));
        } catch (JwtException | IllegalArgumentException | NullPointerException | ClassCastException e) {
            return Optional.empty();
        }
    }

    public long expiraEnSegundos() {
        return expirationMinutes * 60;
    }

    /** Devuelve el usuario del token, o vacío si la firma no es válida, expiró o está mal formado. */
    public Optional<AuthenticatedUser> validar(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            long userId = ((Number) claims.get("userId")).longValue();
            Rol rol = Rol.valueOf(claims.get("rol", String.class));
            return Optional.of(new AuthenticatedUser(userId, claims.getSubject(), rol));
        } catch (JwtException | IllegalArgumentException | NullPointerException | ClassCastException e) {
            return Optional.empty();
        }
    }
}
