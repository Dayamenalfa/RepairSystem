package com.repairsystem.api.service;

import java.util.Optional;

/** Comprobante de corta duración que se entrega al verificar el código y se canjea por la nueva contraseña. */
public interface TokenRestablecimiento {

    record Datos(Long usuarioId, Long codigoId) {
    }

    String emitirRestablecimiento(Long usuarioId, Long codigoId);

    /** Vacío si el token no es de restablecimiento, está mal firmado o ya venció. */
    Optional<Datos> validarRestablecimiento(String token);
}
