package com.fcastro.backend_kpis_management.config;

import java.util.List;

import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.fcastro.backend_kpis_management.services.impl.UserDetailsServiceImpl;

import lombok.RequiredArgsConstructor;

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfiguration {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final AuthEntryPointJwt authEntryPointJwt;
    private final UserDetailsServiceImpl userDetailsService;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(configurationSourceSource()))
                .exceptionHandling(e -> e.authenticationEntryPoint(authEntryPointJwt))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Públicas: preflight CORS, login, versión de la app y health check
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/app/info", "/actuator/health").permitAll()
                        // Perfil propio (ver datos, cambiar contraseña): cualquier usuario autenticado
                        .requestMatchers("/api/me", "/api/me/**").authenticated()
                        // Comisión global: antes que la regla genérica de /api/admin/**
                        .requestMatchers("/api/admin/config/**").hasAuthority("GLOBAL_CONFIG")
                        // Administración de plataforma (zonas, tiendas, usuarios)
                        .requestMatchers("/api/admin/**").hasAuthority("STORES_MANAGE")
                        // Catálogo de tiendas y zonas visibles
                        .requestMatchers(HttpMethod.GET, "/api/stores", "/api/zones").hasAuthority("STORES_VIEW")
                        // Export del dashboard central: antes que la regla genérica de lectura
                        .requestMatchers(HttpMethod.GET, "/api/v1/overview/export").hasAuthority("REPORTS_EXPORT")
                        // Lectura
                        .requestMatchers(HttpMethod.GET, "/api/**").hasAuthority("DATA_READ")
                        // Escritura de horarios: aparte, el coordinador de zona solo los consulta
                        .requestMatchers("/api/v1/schedule", "/api/v1/schedule/**", "/api/v1/shift-templates", "/api/v1/shift-templates/**",
                                "/api/v1/generation-rules", "/api/v1/generation-rules/**").hasAuthority("SCHEDULE_WRITE")
                        // Escritura (POST/PUT/DELETE, incluido el registro de usuarios)
                        .anyRequest().hasAuthority("DATA_WRITE"))
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource configurationSourceSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(
                "http://localhost:3000",
                "http://localhost:5173",
                "http://localhost:4173",
                "https://kpis-management.vercel.app",
                "http://84.247.165.126",
                "http://84.247.165.126:80",
                "http://84.247.165.126:3000",
                "https://kpis-management.online",
                "https://www.kpis-management.online"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        // El frontend lee el nombre del archivo exportado de este header
        configuration.setExposedHeaders(List.of("Content-Disposition"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
