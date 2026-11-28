package com.repairsystem.api.presentation;

import com.repairsystem.api.presentation.dto.AuthDtos.LoginRequest;
import com.repairsystem.api.presentation.dto.AuthDtos.LoginResponse;
import com.repairsystem.api.presentation.dto.AuthDtos.RegistroClienteRequest;
import com.repairsystem.api.presentation.dto.AuthDtos.MensajeResponse;
import com.repairsystem.api.presentation.dto.AuthDtos.RecuperarPasswordRequest;
import com.repairsystem.api.presentation.dto.AuthDtos.RegistroTecnicoRequest;
import com.repairsystem.api.presentation.dto.AuthDtos.RestablecerPasswordRequest;
import com.repairsystem.api.presentation.dto.AuthDtos.TokenTemporalResponse;
import com.repairsystem.api.presentation.dto.AuthDtos.VerificarCodigoRequest;
import com.repairsystem.api.presentation.dto.AuthDtos.UsuarioResponse;
import com.repairsystem.api.security.AuthenticatedUser;
import com.repairsystem.api.service.AuthService;
import com.repairsystem.api.service.RecuperacionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final RecuperacionService recuperacion;

    public AuthController(AuthService authService, RecuperacionService recuperacion) {
        this.authService = authService;
        this.recuperacion = recuperacion;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest peticion) {
        return authService.login(peticion);
    }

    @PostMapping("/registro-cliente")
    public ResponseEntity<UsuarioResponse> registroCliente(@Valid @RequestBody RegistroClienteRequest peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registrarCliente(peticion));
    }

    @PostMapping(value = "/registro-tecnico", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UsuarioResponse> registroTecnico(
            @Valid @ModelAttribute RegistroTecnicoRequest datos,
            @RequestParam(value = "certificado", required = false) MultipartFile certificado) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registrarTecnico(datos, certificado));
    }

    /** Responde siempre lo mismo, exista o no el correo. */
    @PostMapping("/recuperar-password")
    public MensajeResponse recuperarPassword(@Valid @RequestBody RecuperarPasswordRequest peticion) {
        recuperacion.solicitar(peticion.email());
        return new MensajeResponse("Si el correo está registrado, te enviamos un código de 6 dígitos");
    }

    @PostMapping("/verificar-codigo")
    public TokenTemporalResponse verificarCodigo(@Valid @RequestBody VerificarCodigoRequest peticion) {
        return new TokenTemporalResponse(recuperacion.verificar(peticion.email(), peticion.codigo()));
    }

    @PostMapping("/restablecer-password")
    public ResponseEntity<Void> restablecerPassword(@Valid @RequestBody RestablecerPasswordRequest peticion) {
        recuperacion.restablecer(peticion.tokenTemporal(), peticion.nuevaPassword());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public UsuarioResponse me(@AuthenticationPrincipal AuthenticatedUser usuario) {
        return authService.perfil(usuario.id());
    }

    /** La sesión es sin estado: el cliente borra el token. Este endpoint existe por contrato. */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().build();
    }
}
