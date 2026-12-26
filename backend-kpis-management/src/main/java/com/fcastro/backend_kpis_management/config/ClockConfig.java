package com.fcastro.backend_kpis_management.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfig {

    /** Reloj inyectable para que los cálculos dependientes de "hoy" sean testeables. */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
