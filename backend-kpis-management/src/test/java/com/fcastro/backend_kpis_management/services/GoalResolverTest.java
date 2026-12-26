package com.fcastro.backend_kpis_management.services;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.repositories.AdviserRepository;

/**
 * Fixture: noviembre 2026 tiene plantilla; julio y junio no.
 * Asesor 1 en junio: monthly_goal = 71.250.000 y MonthlySummary.goal = 29.250.000 (copia vieja).
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Sql("/fixtures/la_estacion_2026_11.sql")
class GoalResolverTest {

    @Autowired GoalResolver goalResolver;
    @Autowired AdviserRepository adviserRepository;

    @Test
    void conPlantilla_usaLaPlantilla() {
        Adviser a = adviserRepository.findById(1L).orElseThrow();
        assertThat(goalResolver.fullMonth(1L, a, 2026, 11)).isEqualTo(1.0640571428571428E8);
        assertThat(goalResolver.upToDate(1L, a, 2026, 11, LocalDate.of(2026, 11, 20))).isEqualTo(7.02E7);
    }

    @Test
    void sinPlantilla_usaMonthlyGoal() {
        Adviser a = adviserRepository.findById(1L).orElseThrow();
        assertThat(goalResolver.fullMonth(1L, a, 2026, 7)).isEqualTo(62_975_000.0);
        assertThat(goalResolver.upToDate(1L, a, 2026, 7, LocalDate.of(2026, 7, 31))).isEqualTo(62_975_000.0);
    }

    @Test
    void monthlySummaryGoalDistinto_seIgnora() {
        Adviser a = adviserRepository.findById(1L).orElseThrow();
        assertThat(goalResolver.fullMonth(1L, a, 2026, 6)).isEqualTo(71_250_000.0);
        assertThat(goalResolver.upToDate(1L, a, 2026, 6, LocalDate.of(2026, 6, 30))).isEqualTo(71_250_000.0);
    }
}
