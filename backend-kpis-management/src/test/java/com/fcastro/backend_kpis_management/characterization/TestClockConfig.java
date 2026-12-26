package com.fcastro.backend_kpis_management.characterization;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** Reemplaza el Clock de producción por uno cuya fecha fija el test. */
@TestConfiguration
public class TestClockConfig {

    public static class FixedDayClock extends Clock {
        private volatile LocalDate day = LocalDate.of(2026, 11, 20);

        public void setDay(LocalDate day) { this.day = day; }

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return day.atTime(12, 0).toInstant(ZoneOffset.UTC); }
    }

    @Bean
    @Primary
    public FixedDayClock fixedDayClock() {
        return new FixedDayClock();
    }
}
