package com.fcastro.backend_kpis_management.config;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.fcastro.backend_kpis_management.model.entities.AppConfig;
import com.fcastro.backend_kpis_management.model.entities.User;
import com.fcastro.backend_kpis_management.model.enums.Role;
import com.fcastro.backend_kpis_management.repositories.AppConfigRepository;
import com.fcastro.backend_kpis_management.repositories.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class AdminInitializer {

    /** Valores iniciales de la §5.1; solo se siembran si la clave falta. */
    private static final Map<String, String> DEFAULT_CONFIG = Map.of(
            "commission.base_pct", "1.2",
            "commission.threshold_pct", "80");

    private final UserRepository userRepository;
    private final AppConfigRepository appConfigRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username}")
    private String adminUsername;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Bean
    CommandLineRunner createAdminUser() {
        return args -> {
            DEFAULT_CONFIG.forEach((key, value) -> {
                if (!appConfigRepository.existsById(key)) appConfigRepository.save(new AppConfig(key, value));
            });

            User admin = userRepository.findByUsername(adminUsername).orElse(null);
            if (admin == null) {
                admin = new User();
                admin.setUsername(adminUsername);
                admin.setEmail(adminEmail);
                admin.setPassword(passwordEncoder.encode(adminPassword));
                admin.setActive(true);
                log.info("🔥 Usuario ADMIN creado como PLATFORM_ADMIN");
            } else if (admin.getRole() == Role.PLATFORM_ADMIN) {
                log.info("✔ Usuario ADMIN ya existe");
                return;
            } else {
                log.info("Usuario ADMIN pasa a PLATFORM_ADMIN");
            }
            admin.setRole(Role.PLATFORM_ADMIN);
            admin.setStore(null);
            userRepository.save(admin);
        };
    }
}
