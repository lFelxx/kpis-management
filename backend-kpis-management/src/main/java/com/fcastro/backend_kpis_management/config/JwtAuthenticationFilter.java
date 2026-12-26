package com.fcastro.backend_kpis_management.config;

import java.io.IOException;

import io.jsonwebtoken.JwtException;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsServiceImpl;
import com.fcastro.backend_kpis_management.util.JwtUtils;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    /** El frontend reconoce este mensaje exacto y lleva al usuario a Mi perfil. */
    public static final String PASSWORD_CHANGE_REQUIRED = "Debes cambiar tu contraseña temporal antes de continuar";
    private static final java.util.Set<String> ALLOWED_WHILE_TEMPORARY = java.util.Set.of("/api/me", "/api/me/password", "/api/app/info");

    private final JwtUtils jwtUtils;
    private final UserDetailsServiceImpl userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        var authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.info("La petición no tiene token");
            filterChain.doFilter(request, response);
            return;
        }

        var token = authHeader.substring(7);
        String username;
        try {
            username = jwtUtils.extractUsername(token);
        } catch (JwtException | IllegalArgumentException e) {
            // Token expirado, malformado o con firma inválida: sigue sin autenticar y la ruta protegida responde 401
            log.warn("Token JWT inválido: {}", e.getMessage());
            filterChain.doFilter(request, response);
            return;
        }

        var authentication = SecurityContextHolder.getContext().getAuthentication();

        if (username != null && authentication == null) {
            log.info("Cargando usuario al contexto: {}", username);

            try {
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                // Un usuario desactivado pierde el acceso ya, no al vencer su token
                if (userDetails.isEnabled() && jwtUtils.validateToken(token, userDetails)) {
                    var authToken = new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities());

                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                    log.info("Usuario autenticado correctamente: {}", username);

                    // Con contraseña temporal solo puede ver su perfil y cambiarla
                    if (userDetails instanceof UserDetailsImpl u && u.isMustChangePassword()
                            && !ALLOWED_WHILE_TEMPORARY.contains(request.getRequestURI().substring(request.getContextPath().length()))) {
                        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        response.setContentType("application/json;charset=UTF-8");
                        response.getWriter().write("{\"status\":403,\"message\":\"" + PASSWORD_CHANGE_REQUIRED
                                + "\",\"timestamp\":" + System.currentTimeMillis() + "}");
                        return;
                    }
                } else {
                    log.warn("Token inválido para usuario: {}", username);
                }
            } catch (Exception e) {
                log.error("Error al cargar usuario: {}", e.getMessage());
            }
        }

        filterChain.doFilter(request, response);
    }
}
