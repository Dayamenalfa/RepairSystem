package com.repairsystem.api.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Frena el abuso en los endpoints públicos: los de {@code /api/auth} (login, registro, recuperación) y la
 * consulta de seguimiento. Cuenta por dirección IP; en producción la IP real llega por las cabeceras del proxy.
 */
public class LimitePeticionesFilter extends OncePerRequestFilter {

    private final LimitadorPeticiones auth;
    private final LimitadorPeticiones seguimiento;

    public LimitePeticionesFilter(LimitadorPeticiones auth, LimitadorPeticiones seguimiento) {
        this.auth = auth;
        this.seguimiento = seguimiento;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        LimitadorPeticiones limitador = limitadorPara(request);
        if (limitador != null && !limitador.permitir(request.getRemoteAddr())) {
            response.setHeader("Retry-After", String.valueOf(limitador.segundosDeEspera()));
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setCharacterEncoding("UTF-8");
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"status\":429,\"error\":\"Too Many Requests\""
                    + ",\"message\":\"Demasiadas solicitudes. Espera un momento e intenta de nuevo\""
                    + ",\"details\":[],\"timestamp\":\"" + Instant.now() + "\""
                    + ",\"path\":\"" + request.getRequestURI().replace("\\", "\\\\").replace("\"", "\\\"") + "\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    private LimitadorPeticiones limitadorPara(HttpServletRequest request) {
        String ruta = request.getRequestURI();
        if ("POST".equals(request.getMethod()) && ruta.startsWith("/api/auth/")) {
            return auth;
        }
        if ("GET".equals(request.getMethod()) && ruta.startsWith("/api/seguimiento/")) {
            return seguimiento;
        }
        return null;
    }
}
