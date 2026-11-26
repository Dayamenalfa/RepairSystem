package com.repairsystem.api.presentation.dto;

import com.repairsystem.api.domain.EstadoUsuario;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.Usuario;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Peticiones y respuestas de autenticación. Los nombres de campos siguen docs/architecture/contrato-api.md. */
public final class AuthDtos {

    public static final String PASSWORD_REGEX = "^(?=.*[A-Z])(?=.*\\d).{8,64}$";
    public static final String PASSWORD_MENSAJE =
            "La contraseña debe tener entre 8 y 64 caracteres, una mayúscula y un número";

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "El correo es obligatorio") @Email(message = "Correo no válido") String email,
            @NotBlank(message = "La contraseña es obligatoria") String password) {
    }

    public record UsuarioResponse(
            Long id, String nombres, String apellidos, String email, Rol rol, EstadoUsuario estado) {

        public static UsuarioResponse de(Usuario u) {
            return new UsuarioResponse(
                    u.getId(), u.getNombres(), u.getApellidos(), u.getEmail(), u.getRol(), u.getEstado());
        }
    }

    public record RecuperarPasswordRequest(
            @NotBlank(message = "El correo es obligatorio") @Email(message = "Correo no válido") String email) {
    }

    public record VerificarCodigoRequest(
            @NotBlank(message = "El correo es obligatorio") @Email(message = "Correo no válido") String email,
            @NotBlank(message = "El código es obligatorio")
            @Pattern(regexp = "\\s*\\d{6}\\s*", message = "El código tiene 6 dígitos") String codigo) {
    }

    public record TokenTemporalResponse(String tokenTemporal) {
    }

    public record RestablecerPasswordRequest(
            @NotBlank(message = "El permiso temporal es obligatorio") String tokenTemporal,
            @NotBlank(message = "La contraseña es obligatoria")
            @Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MENSAJE) String nuevaPassword) {
    }

    /** Respuesta de texto simple. */
    public record MensajeResponse(String mensaje) {
    }

    public record LoginResponse(String token, long expiresIn, UsuarioResponse usuario) {
    }

    public record RegistroClienteRequest(
            @NotBlank(message = "Los nombres son obligatorios")
            @Size(min = 2, max = 100, message = "Los nombres deben tener entre 2 y 100 caracteres") String nombres,
            @NotBlank(message = "Los apellidos son obligatorios")
            @Size(min = 2, max = 100, message = "Los apellidos deben tener entre 2 y 100 caracteres") String apellidos,
            @NotBlank(message = "El documento es obligatorio")
            @Pattern(regexp = "\\d{6,12}", message = "El documento debe tener entre 6 y 12 dígitos") String documento,
            @NotBlank(message = "El correo es obligatorio")
            @Email(message = "Correo no válido") @Size(max = 150) String email,
            @NotBlank(message = "El teléfono es obligatorio")
            @Pattern(regexp = "\\d{7,15}", message = "El teléfono debe tener entre 7 y 15 dígitos") String telefono,
            @Size(max = 200, message = "La dirección admite máximo 200 caracteres") String direccion,
            @Size(max = 80, message = "La ciudad admite máximo 80 caracteres") String ciudad,
            @NotBlank(message = "La contraseña es obligatoria")
            @Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MENSAJE) String password,
            @AssertTrue(message = "Debes aceptar el tratamiento de datos personales") boolean aceptaTratamientoDatos) {
    }

    public record RegistroTecnicoRequest(
            @NotBlank(message = "Los nombres son obligatorios")
            @Size(min = 2, max = 100, message = "Los nombres deben tener entre 2 y 100 caracteres") String nombres,
            @NotBlank(message = "Los apellidos son obligatorios")
            @Size(min = 2, max = 100, message = "Los apellidos deben tener entre 2 y 100 caracteres") String apellidos,
            @NotBlank(message = "El documento es obligatorio")
            @Pattern(regexp = "\\d{6,12}", message = "El documento debe tener entre 6 y 12 dígitos") String documento,
            @NotBlank(message = "El correo es obligatorio")
            @Email(message = "Correo no válido") @Size(max = 150) String email,
            @NotBlank(message = "El teléfono es obligatorio")
            @Pattern(regexp = "\\d{7,15}", message = "El teléfono debe tener entre 7 y 15 dígitos") String telefono,
            @NotBlank(message = "El nombre del taller es obligatorio")
            @Size(max = 120, message = "El nombre del taller admite máximo 120 caracteres") String nombreTaller,
            @Size(max = 200, message = "La dirección admite máximo 200 caracteres") String direccionTaller,
            @Size(max = 100, message = "La especialidad admite máximo 100 caracteres") String especialidad,
            @NotBlank(message = "La contraseña es obligatoria")
            @Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MENSAJE) String password,
            @AssertTrue(message = "Debes aceptar el tratamiento de datos personales") boolean aceptaTratamientoDatos) {
    }
}
