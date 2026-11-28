package com.repairsystem.api.security;

import com.repairsystem.api.repository.UsuarioRepository;
import java.io.IOException;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Evita que Spring cree un usuario y una contraseña de ejemplo: la autenticación es solo por JWT. */
    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            throw new UsernameNotFoundException(username);
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http, JwtService jwtService, UsuarioRepository usuarios,
            @Value("${app.rate-limit.auth-per-minute:30}") int authPorMinuto,
            @Value("${app.rate-limit.tracking-per-minute:60}") int seguimientoPorMinuto) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error", "/api/health").permitAll()
                        .requestMatchers(HttpMethod.POST,
                                "/api/auth/login",
                                "/api/auth/registro-cliente",
                                "/api/auth/registro-tecnico",
                                "/api/auth/recuperar-password",
                                "/api/auth/verificar-codigo",
                                "/api/auth/restablecer-password").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/seguimiento/**").permitAll()
                        // Las fotos se piden desde <img>, que no envía el token. El nombre es un UUID imposible de adivinar.
                        .requestMatchers(HttpMethod.GET, "/api/archivos/fotos/*").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/dispositivos").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.PUT, "/api/dispositivos/*").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.DELETE, "/api/dispositivos/*").hasRole("CLIENTE")
                        .requestMatchers("/api/clientes", "/api/clientes/**").hasRole("TECNICO")
                        .requestMatchers("/api/materiales", "/api/materiales/**").hasRole("TECNICO")
                        .requestMatchers("/api/proveedores", "/api/proveedores/**").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.GET, "/api/taller/configuracion").hasAnyRole("CLIENTE", "TECNICO")
                        .requestMatchers(HttpMethod.PUT, "/api/taller/configuracion").hasRole("TECNICO")
                        .requestMatchers("/api/servicios", "/api/servicios/**").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.GET, "/api/catalogo/opciones").hasAnyRole("CLIENTE", "TECNICO")
                        .requestMatchers(HttpMethod.GET, "/api/cotizaciones", "/api/cotizaciones/*")
                                .hasAnyRole("CLIENTE", "TECNICO")
                        .requestMatchers(HttpMethod.POST, "/api/cotizaciones").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.PATCH, "/api/cotizaciones/*/respuesta").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.PATCH, "/api/cotizaciones/*").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.GET, "/api/calendario").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.GET, "/api/calendario/disponibilidad")
                                .hasAnyRole("CLIENTE", "TECNICO")
                        .requestMatchers(HttpMethod.POST, "/api/domicilios").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.GET, "/api/domicilios").hasAnyRole("CLIENTE", "TECNICO")
                        .requestMatchers(HttpMethod.PATCH, "/api/domicilios/*/estado").hasAnyRole("CLIENTE", "TECNICO")
                        .requestMatchers(HttpMethod.GET, "/api/resenas").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.POST, "/api/ordenes/*/resena").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.PATCH, "/api/ordenes/*/respuesta").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.GET, "/api/noticias").hasAnyRole("CLIENTE", "TECNICO")
                        .requestMatchers(HttpMethod.POST, "/api/noticias").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.PUT, "/api/noticias/*").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.DELETE, "/api/noticias/*").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.PATCH, "/api/noticias/vistas", "/api/noticias/*/vista")
                                .hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.GET, "/api/tienda/marcas", "/api/tienda/enlaces")
                                .hasAnyRole("CLIENTE", "TECNICO")
                        .requestMatchers(HttpMethod.POST, "/api/tienda/enlaces").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.PUT, "/api/tienda/enlaces/*").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.DELETE, "/api/tienda/enlaces/*").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.POST, "/api/chat/conversaciones").hasRole("TECNICO")
                        .requestMatchers("/api/chat/**").hasAnyRole("CLIENTE", "TECNICO")
                        .requestMatchers("/api/estadisticas/**").hasRole("TECNICO")
                        .requestMatchers("/api/ordenes/*/materiales").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.POST, "/api/ordenes/*/pagos").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.POST, "/api/ordenes/*/fotos").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.POST, "/api/ordenes").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.PATCH,
                                "/api/ordenes/*/estado", "/api/ordenes/*/prioridad", "/api/ordenes/*/costos")
                                .hasRole("TECNICO")
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((request, response, ex) -> escribirError(
                                response, HttpStatus.UNAUTHORIZED, "Debes iniciar sesión", request.getRequestURI()))
                        .accessDeniedHandler((request, response, ex) -> escribirError(
                                response, HttpStatus.FORBIDDEN, "No tienes permisos para esta acción",
                                request.getRequestURI())))
                .addFilterBefore(new LimitePeticionesFilter(
                                new LimitadorPeticiones(authPorMinuto, Duration.ofMinutes(1)),
                                new LimitadorPeticiones(seguimientoPorMinuto, Duration.ofMinutes(1))),
                        UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, usuarios),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /** Respuesta de error con el mismo formato JSON que el resto de la API. */
    private static void escribirError(
            jakarta.servlet.http.HttpServletResponse response, HttpStatus status, String mensaje, String path)
            throws IOException {
        response.setStatus(status.value());
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        String json = "{\"status\":" + status.value()
                + ",\"error\":\"" + status.getReasonPhrase() + "\""
                + ",\"message\":\"" + mensaje + "\""
                + ",\"details\":[]"
                + ",\"timestamp\":\"" + java.time.Instant.now() + "\""
                + ",\"path\":\"" + path.replace("\\", "\\\\").replace("\"", "\\\"") + "\"}";
        response.getWriter().write(json);
    }
}
