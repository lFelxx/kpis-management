package com.fcastro.backend_kpis_management.characterization;

import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.repositories.AdviserRepository;
import com.fcastro.backend_kpis_management.services.CommissionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

class CommissionCharacterizationTest extends CharacterizationTestBase {

    @Autowired CommissionService commissionService;
    @Autowired AdviserRepository adviserRepository;

    @Test
    void comision_mensual_nov_2026_por_asesor() throws Exception {
        clock.setDay(LocalDate.of(2026, 12, 1)); // "ayer" = 30 nov: mes completo
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("storeAchievementPct", commissionService.computeStoreGoalAchievementPercent(1L, 2026, 11, LocalDate.of(2026, 11, 30)));
        Map<Long, Double> perAdviser = new java.util.TreeMap<>();
        for (Adviser a : adviserRepository.findAll()) {
            Adviser full = adviserRepository.findByIdWithMonthlySummaries(a.getId()).orElseThrow();
            perAdviser.put(a.getId(), commissionService.computeMonthlyCommissionsForAdviser(1L, full, 2026).get(10));
        }
        out.put("commissionNov2026ByAdviserId", perAdviser);
        Snapshot.assertMatches("commission_monthly_2026_11", out);
    }

    @Test
    void comision_anual_2026_asesor_sobre_y_bajo_umbral() throws Exception {
        clock.setDay(LocalDate.of(2026, 12, 1));
        Map<String, Object> out = new LinkedHashMap<>();
        List<Double> storeAchByMonth = new java.util.ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            LocalDate last = LocalDate.of(2026, m, 1).withDayOfMonth(LocalDate.of(2026, m, 1).lengthOfMonth());
            LocalDate cutoff = last.isBefore(LocalDate.of(2026, 11, 30)) ? last : LocalDate.of(2026, 11, 30);
            storeAchByMonth.add(commissionService.computeStoreGoalAchievementPercent(1L, 2026, m, cutoff));
        }
        out.put("storeAchievementByMonth", storeAchByMonth);
        for (long id : new long[]{1L, 13L}) {
            Adviser a = adviserRepository.findByIdWithMonthlySummaries(id).orElseThrow();
            out.put("adviser" + id, commissionService.computeMonthlyCommissionsForAdviser(1L, a, 2026));
        }
        Snapshot.assertMatches("commission_annual_2026", out);
    }
}
