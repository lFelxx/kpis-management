package com.fcastro.backend_kpis_management.services;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.model.entities.Goal;
import com.fcastro.backend_kpis_management.repositories.BudgetTemplateRepository;
import com.fcastro.backend_kpis_management.repositories.GoalRepository;

import lombok.RequiredArgsConstructor;

/**
 * Única fuente de la meta de un asesor (B1): la plantilla diaria del mes y, si ese mes no
 * tiene plantilla, la meta manual de {@code monthly_goal}. Nunca lee {@code MonthlySummary.goal}.
 */
@Component
@RequiredArgsConstructor
public class GoalResolver {

    private final BudgetTemplateRepository budgetTemplateRepository;
    private final BudgetTemplateService budgetTemplateService;
    private final GoalRepository goalRepository;

    /** Meta acumulada hasta {@code cutoff} (inclusive). */
    public double upToDate(Long storeId, Adviser a, int year, int month, LocalDate cutoff) {
        return upToDate(storeId, List.of(a), year, month, cutoff).getOrDefault(a.getId(), 0.0);
    }

    /** Meta del mes completo. */
    public double fullMonth(Long storeId, Adviser a, int year, int month) {
        return fullMonth(storeId, List.of(a), year, month).getOrDefault(a.getId(), 0.0);
    }

    public Map<Long, Double> upToDate(Long storeId, List<Adviser> advisers, int year, int month, LocalDate cutoff) {
        if (advisers.isEmpty()) return Map.of();
        if (hasTemplate(storeId, year, month)) {
            return budgetTemplateService.calculateGoalsUpToDatePerAdviser(storeId, year, month, cutoff, ids(advisers));
        }
        return manualGoals(advisers, year, month);
    }

    public Map<Long, Double> fullMonth(Long storeId, List<Adviser> advisers, int year, int month) {
        if (advisers.isEmpty()) return Map.of();
        if (hasTemplate(storeId, year, month)) {
            return budgetTemplateService.calculateFullMonthGoalsPerAdviser(storeId, year, month, ids(advisers));
        }
        return manualGoals(advisers, year, month);
    }

    /**
     * Meta de la tienda hasta {@code cutoff}: con plantilla es el PAF (suma de montos diarios);
     * sin plantilla, la suma de las metas manuales de {@code advisers}.
     */
    public double storeUpToDate(Long storeId, List<Adviser> advisers, int year, int month, LocalDate cutoff) {
        if (hasTemplate(storeId, year, month)) {
            return budgetTemplateService.calculatePafUpToDate(storeId, year, month, cutoff);
        }
        return manualGoals(advisers, year, month).values().stream().mapToDouble(Double::doubleValue).sum();
    }

    private boolean hasTemplate(Long storeId, int year, int month) {
        return budgetTemplateRepository.existsByStoreIdAndYearAndMonth(storeId, year, month);
    }

    private Map<Long, Double> manualGoals(List<Adviser> advisers, int year, int month) {
        return advisers.stream().collect(Collectors.toMap(
                Adviser::getId,
                a -> goalRepository.findByAdviserIdAndYearAndMonth(a.getId(), year, month)
                        .map(Goal::getGoalValue)
                        .orElse(0.0),
                (x, y) -> x));
    }

    private static List<Long> ids(List<Adviser> advisers) {
        return advisers.stream().map(Adviser::getId).toList();
    }
}
