package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.repairsystem.api.domain.CodigoRecuperacion;
import com.repairsystem.api.domain.EstadoCodigo;
import com.repairsystem.api.domain.EstadoUsuario;
import com.repairsystem.api.domain.Usuario;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.CodigoRecuperacionRepository;
import com.repairsystem.api.repository.UsuarioRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

class RecuperacionServiceTest {

    /** Reloj que se mueve a mano. */
    private static final class RelojFalso extends Clock {
        Instant ahora = Instant.parse("2026-11-26T15:00:00Z");

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return ahora; }

        void avanzar(Duration d) { ahora = ahora.plus(d); }
    }

    /** Correo falso: guarda lo que se enviaría. */
    private static final class CorreoFalso implements CorreoSender {
        record Enviado(String para, String asunto, String texto) { }
        final List<Enviado> enviados = new ArrayList<>();

        @Override
        public void enviar(String para, String asunto, String texto) {
            enviados.add(new Enviado(para, asunto, texto));
        }
    }

    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final CodigoRecuperacionRepository codigos = mock(CodigoRecuperacionRepository.class);
    private final RelojFalso reloj = new RelojFalso();
    private final CorreoFalso correo = new CorreoFalso();
    private final List<CodigoRecuperacion> guardados = new ArrayList<>();
    private final Usuario ana = usuario(10L, "ana@correo.com", EstadoUsuario.ACTIVO);

    private final PasswordEncoder encoder = new PasswordEncoder() {
        @Override public String encode(CharSequence raw) { return "hash:" + raw; }
        @Override public boolean matches(CharSequence raw, String encoded) { return encoded.equals("hash:" + raw); }
    };

    private final TokenRestablecimiento tokens = new TokenRestablecimiento() {
        @Override
        public String emitirRestablecimiento(Long usuarioId, Long codigoId) {
            return "token:" + usuarioId + ":" + codigoId;
        }

        @Override
        public Optional<Datos> validarRestablecimiento(String token) {
            if (token == null || !token.startsWith("token:")) {
                return Optional.empty();
            }
            String[] partes = token.split(":");
            return Optional.of(new Datos(Long.valueOf(partes[1]), Long.valueOf(partes[2])));
        }
    };

    private final RecuperacionService servicio =
            new RecuperacionService(usuarios, codigos, encoder, tokens, correo, reloj);

    RecuperacionServiceTest() {
        when(usuarios.findByEmail("ana@correo.com")).thenReturn(Optional.of(ana));
        when(codigos.save(any(CodigoRecuperacion.class))).thenAnswer(i -> {
            CodigoRecuperacion c = i.getArgument(0);
            if (c.getId() == null) {
                c.setId(50L + guardados.size());
                guardados.add(c);
            }
            return c;
        });
        when(codigos.findById(anyLong())).thenAnswer(i -> {
            Long id = i.getArgument(0);
            return guardados.stream().filter(c -> c.getId().equals(id)).findFirst();
        });
        when(codigos.findFirstByUsuarioIdOrderByIdDesc(anyLong())).thenAnswer(i -> {
            Long id = i.getArgument(0);
            return guardados.stream().filter(c -> c.getUsuario().getId().equals(id))
                    .reduce((a, b) -> b);
        });
        when(codigos.findFirstByUsuarioIdAndEstadoOrderByIdDesc(anyLong(), any(EstadoCodigo.class))).thenAnswer(i -> {
            Long id = i.getArgument(0);
            EstadoCodigo estado = i.getArgument(1);
            return guardados.stream()
                    .filter(c -> c.getUsuario().getId().equals(id) && c.getEstado() == estado)
                    .reduce((a, b) -> b);
        });
        when(codigos.findByUsuarioIdAndEstado(anyLong(), any(EstadoCodigo.class))).thenAnswer(i -> {
            Long id = i.getArgument(0);
            EstadoCodigo estado = i.getArgument(1);
            return guardados.stream()
                    .filter(c -> c.getUsuario().getId().equals(id) && c.getEstado() == estado).toList();
        });
    }

    private static Usuario usuario(long id, String email, EstadoUsuario estado) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNombres("Ana");
        u.setEmail(email);
        u.setEstado(estado);
        u.setPasswordHash("hash:ClaveVieja1");
        return u;
    }

    /** El código de 6 dígitos que quedó escrito en el último correo. */
    private String codigoDelUltimoCorreo() {
        Matcher m = Pattern.compile("\\b\\d{6}\\b").matcher(correo.enviados.get(correo.enviados.size() - 1).texto());
        assertTrue(m.find(), "el correo debe traer un código de 6 dígitos");
        return m.group();
    }

    private static HttpStatus estadoDe(Runnable accion) {
        return assertThrows(ApiException.class, accion::run).getStatus();
    }

    // ---- paso 1: solicitar ----

    @Test
    void enviaUnCodigoDeSeisDigitosQueVenceEnQuinceMinutos() {
        servicio.solicitar("  ANA@correo.com ");

        assertEquals(1, correo.enviados.size());
        assertEquals("ana@correo.com", correo.enviados.get(0).para());
        assertEquals(1, guardados.size());
        CodigoRecuperacion c = guardados.get(0);
        assertEquals(EstadoCodigo.PENDIENTE, c.getEstado());
        assertEquals(reloj.ahora.plus(Duration.ofMinutes(15)), c.getFechaExpiracion());
        assertEquals("hash:" + codigoDelUltimoCorreo(), c.getCodigoHash());
    }

    @Test
    void elCodigoNoSeGuardaEnClaro() {
        servicio.solicitar("ana@correo.com");

        assertNotEquals(codigoDelUltimoCorreo(), guardados.get(0).getCodigoHash());
    }

    @Test
    void conUnCorreoDesconocidoNoHaceNadaYNoFalla() {
        servicio.solicitar("nadie@correo.com");

        assertTrue(correo.enviados.isEmpty());
        assertTrue(guardados.isEmpty());
    }

    @Test
    void conUnaCuentaNoActivaNoEnviaNada() {
        ana.setEstado(EstadoUsuario.BLOQUEADO);

        servicio.solicitar("ana@correo.com");

        assertTrue(correo.enviados.isEmpty());
    }

    @Test
    void noSeEnviaOtroCodigoAntesDeUnMinuto() {
        servicio.solicitar("ana@correo.com");
        reloj.avanzar(Duration.ofSeconds(30));

        servicio.solicitar("ana@correo.com");

        assertEquals(1, correo.enviados.size());
        assertEquals(1, guardados.size());
    }

    @Test
    void unCodigoNuevoAnulaElAnterior() {
        servicio.solicitar("ana@correo.com");
        String primero = codigoDelUltimoCorreo();
        reloj.avanzar(Duration.ofSeconds(61));

        servicio.solicitar("ana@correo.com");

        assertEquals(2, correo.enviados.size());
        assertEquals(EstadoCodigo.EXPIRADO, guardados.get(0).getEstado());
        assertEquals(EstadoCodigo.PENDIENTE, guardados.get(1).getEstado());
        // El código viejo ya no sirve (salvo que por azar se repita el mismo número).
        if (!primero.equals(codigoDelUltimoCorreo())) {
            assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.verificar("ana@correo.com", primero)));
        }
    }

    // ---- paso 2: verificar ----

    @Test
    void conElCodigoCorrectoEntregaElComprobante() {
        servicio.solicitar("ana@correo.com");

        String token = servicio.verificar("ana@correo.com", codigoDelUltimoCorreo());

        assertEquals("token:10:50", token);
    }

    @Test
    void aceptaElCodigoConEspaciosAlrededor() {
        servicio.solicitar("ana@correo.com");

        assertEquals("token:10:50", servicio.verificar("ana@correo.com", " " + codigoDelUltimoCorreo() + " "));
    }

    @Test
    void unCodigoIncorrectoDa400YSumaUnIntento() {
        servicio.solicitar("ana@correo.com");
        String bueno = codigoDelUltimoCorreo();
        String malo = bueno.equals("000000") ? "000001" : "000000";

        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.verificar("ana@correo.com", malo)));

        assertEquals(1, guardados.get(0).getIntentos());
        assertEquals(EstadoCodigo.PENDIENTE, guardados.get(0).getEstado());
        assertEquals("token:10:50", servicio.verificar("ana@correo.com", bueno));
    }

    @Test
    void alQuintoErrorElCodigoDejaDeServir() {
        servicio.solicitar("ana@correo.com");
        String bueno = codigoDelUltimoCorreo();
        String malo = bueno.equals("000000") ? "000001" : "000000";

        for (int i = 0; i < RecuperacionService.MAX_INTENTOS; i++) {
            assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.verificar("ana@correo.com", malo)));
        }

        assertEquals(EstadoCodigo.EXPIRADO, guardados.get(0).getEstado());
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.verificar("ana@correo.com", bueno)));
    }

    @Test
    void unCodigoVencidoNoSirve() {
        servicio.solicitar("ana@correo.com");
        String codigo = codigoDelUltimoCorreo();
        reloj.avanzar(Duration.ofMinutes(16));

        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.verificar("ana@correo.com", codigo)));
        assertEquals(EstadoCodigo.EXPIRADO, guardados.get(0).getEstado());
    }

    @Test
    void verificarConUnCorreoDesconocidoDaElMismoError() {
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.verificar("nadie@correo.com", "123456")));
    }

    @Test
    void verificarSinHaberPedidoCodigoDaElMismoError() {
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.verificar("ana@correo.com", "123456")));
    }

    // ---- paso 3: restablecer ----

    @Test
    void cambiaLaContrasenaYGastaElCodigo() {
        servicio.solicitar("ana@correo.com");
        String token = servicio.verificar("ana@correo.com", codigoDelUltimoCorreo());
        ana.setIntentosFallidos(3);
        ana.setBloqueadoHasta(reloj.ahora.plusSeconds(600));

        servicio.restablecer(token, "ClaveNueva1");

        assertEquals("hash:ClaveNueva1", ana.getPasswordHash());
        assertEquals(0, ana.getIntentosFallidos());
        assertEquals(null, ana.getBloqueadoHasta());
        assertEquals(EstadoCodigo.USADO, guardados.get(0).getEstado());
        assertEquals(reloj.ahora, guardados.get(0).getFechaUso());
        assertEquals("Tu contraseña fue cambiada", correo.enviados.get(correo.enviados.size() - 1).asunto());
        assertFalse(correo.enviados.get(correo.enviados.size() - 1).texto().contains("ClaveNueva1"));
    }

    @Test
    void elComprobanteSirveUnaSolaVez() {
        servicio.solicitar("ana@correo.com");
        String token = servicio.verificar("ana@correo.com", codigoDelUltimoCorreo());
        servicio.restablecer(token, "ClaveNueva1");

        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.restablecer(token, "OtraClave2")));
        assertEquals("hash:ClaveNueva1", ana.getPasswordHash());
    }

    @Test
    void unComprobanteInventadoSeRechaza() {
        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.restablecer("cualquier-cosa", "ClaveNueva1")));
        assertEquals("hash:ClaveVieja1", ana.getPasswordHash());
    }

    @Test
    void unComprobanteDeOtroUsuarioNoCambiaNada() {
        servicio.solicitar("ana@correo.com");

        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.restablecer("token:99:50", "ClaveNueva1")));
        assertEquals("hash:ClaveVieja1", ana.getPasswordHash());
    }

    @Test
    void siElCodigoVencioNoSePuedeCambiarLaContrasena() {
        servicio.solicitar("ana@correo.com");
        String token = servicio.verificar("ana@correo.com", codigoDelUltimoCorreo());
        reloj.avanzar(Duration.ofMinutes(16));

        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.restablecer(token, "ClaveNueva1")));
        assertEquals("hash:ClaveVieja1", ana.getPasswordHash());
    }

    @Test
    void siSeBloqueoLaCuentaEntreMedioNoSeCambia() {
        servicio.solicitar("ana@correo.com");
        String token = servicio.verificar("ana@correo.com", codigoDelUltimoCorreo());
        ana.setEstado(EstadoUsuario.BLOQUEADO);

        assertEquals(HttpStatus.BAD_REQUEST, estadoDe(() -> servicio.restablecer(token, "ClaveNueva1")));
    }
}
