package com.repairsystem.api.security;

import com.repairsystem.api.domain.Rol;

/** Usuario autenticado que se guarda en el contexto de seguridad (viene del token JWT). */
public record AuthenticatedUser(Long id, String email, Rol rol) {
}
