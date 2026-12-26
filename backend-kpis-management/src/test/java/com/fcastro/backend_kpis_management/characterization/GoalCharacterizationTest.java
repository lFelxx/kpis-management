package com.fcastro.backend_kpis_management.characterization;

import com.fcastro.backend_kpis_management.services.BudgetTemplateService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Asesor 1: sin exclusiones. Asesor 13: excluido el 2026-11-24. Todos los días del fixture tienen conteo manual (override). */
class GoalCharacterizationTest extends CharacterizationTestBase {

    @Autowired BudgetTemplateService budgetTemplateService;

    @Test
    void metas_up_to_date_y_mes_completo_con_y_sin_exclusiones() throws Exception {
        List<Long> ids = List.of(1L, 13L);
        Map<String, Object> out = new LinkedHashMap<>();
        for (int day : new int[]{20, 30}) {
            LocalDate cutoff = LocalDate.of(2026, 11, day);
            out.put("pafUpTo_" + day, budgetTemplateService.calculatePafUpToDate(1L, 2026, 11, cutoff));
            out.put("upToDate_" + day, new TreeMap<>(budgetTemplateService.calculateGoalsUpToDatePerAdviser(1L, 2026, 11, cutoff, ids)));
        }
        out.put("fullMonth", new TreeMap<>(budgetTemplateService.calculateFullMonthGoalsPerAdviser(1L, 2026, 11, ids)));
        Snapshot.assertMatches("goals_2026_11", out);
    }
}
