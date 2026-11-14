package com.repairsystem.api.security;

import com.repairsystem.api.domain.EstadoUsuario;
import com.repairsystem.api.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Lee el encabezado "Authorization: Bearer ...", valida el token y confirma que la cuenta siga activa.
 * No es un @Component: se registra solo dentro de la cadena de seguridad (SecurityConfig).
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIJO = "Bearer ";

    private final JwtService jwtService;
    private final UsuarioRepository usuarios;

    public JwtAuthenticationFilter(JwtService jwtService, UsuarioRepository usuarios) {
        this.jwtService = jwtService;
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(PREFIJO)) {
            jwtService.validar(header.substring(PREFIJO.length()))
                    .filter(u -> usuarios.findById(u.id())
                            .map(entidad -> entidad.getEstado() == EstadoUsuario.ACTIVO)
                            .orElse(false))
                    .ifPresent(u -> {
                        var autoridad = new SimpleGrantedAuthority("ROLE_" + u.rol().name());
                        var autenticacion = new UsernamePasswordAuthenticationToken(u, null, List.of(autoridad));
                        SecurityContextHolder.getContext().setAuthentication(autenticacion);
                    });
        }
        chain.doFilter(request, response);
    }
}
