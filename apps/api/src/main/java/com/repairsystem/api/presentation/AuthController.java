package com.repairsystem.api.presentation;

import com.repairsystem.api.presentation.dto.AuthDtos.LoginRequest;
import com.repairsystem.api.presentation.dto.AuthDtos.LoginResponse;
import com.repairsystem.api.presentation.dto.AuthDtos.RegistroClienteRequest;
import com.repairsystem.api.presentation.dto.AuthDtos.RegistroTecnicoRequest;
import com.repairsystem.api.presentation.dto.AuthDtos.UsuarioResponse;
import com.repairsystem.api.security.AuthenticatedUser;
import com.repairsystem.api.service.AuthService;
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

    public AuthController(AuthService authService) {
        this.authService = authService;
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
