package com.fcastro.backend_kpis_management.services.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.model.entities.MonthlySummary;
import com.fcastro.backend_kpis_management.model.enums.TeamRole;
import com.fcastro.backend_kpis_management.repositories.AdviserRepository;
import com.fcastro.backend_kpis_management.repositories.MonthlySummaryRepository;
import com.fcastro.backend_kpis_management.services.AppConfigService;
import com.fcastro.backend_kpis_management.services.CommissionService;
import com.fcastro.backend_kpis_management.services.GoalResolver;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CommissionServiceImpl implements CommissionService {

    private static final RoundingMode RM = RoundingMode.HALF_UP;
    private static final int STORE_ACHIEVEMENT_SCALE = 2;
    private static final int EFFECTIVE_RATE_PERCENT_SCALE = 2;
    private static final int MONEY_SCALE = 0;

    private final AdviserRepository adviserRepository;
    private final MonthlySummaryRepository monthlySummaryRepository;
    private final GoalResolver goalResolver;
    private final AppConfigService appConfigService;
    private final Clock clock;

    @Override
    public double computeStoreGoalAchievementPercent(Long storeId, int year, int month, LocalDate cutoffDate) {
        List<Adviser> active = adviserRepository.findActiveSellingByStore(storeId, TeamRole.NON_SELLING);
        if (active.isEmpty()) return 0.0;

        List<MonthlySummary> summaries = monthlySummaryRepository.findByStoreAndYearAndMonth(storeId, year, month);
        double totalSales = summaries.stream().mapToDouble(MonthlySummary::getTotalSales).sum();
        double totalGoal = goalResolver.storeUpToDate(storeId, active, year, month, cutoffDate);

        if (totalGoal <= 0) return 0.0;
        return round((totalSales / totalGoal) * 100.0, STORE_ACHIEVEMENT_SCALE);
    }

    @Override
    public double computeEffectiveCommissionRatePercent(Long storeId, double storeAchievementPercent) {
        double ach = round(storeAchievementPercent, STORE_ACHIEVEMENT_SCALE);
        BigDecimal basePercent = appConfigService.commissionBasePct();
        if (ach < appConfigService.commissionThresholdPct(storeId)) return 0.0;
        if (ach >= 100.0) return basePercent.doubleValue();
        return basePercent
                .multiply(BigDecimal.valueOf(ach))
                .divide(BigDecimal.valueOf(100), EFFECTIVE_RATE_PERCENT_SCALE, RM)
                .doubleValue();
    }

    @Override
    public double computeCommission(Long storeId, double adviserSales, double storeAchievementPercent) {
        if (adviserSales <= 0 || Double.isNaN(adviserSales)) return 0.0;
        double effectiveRatePercent = computeEffectiveCommissionRatePercent(storeId, storeAchievementPercent);
        if (effectiveRatePercent <= 0) return 0.0;
        BigDecimal ventas = BigDecimal.valueOf(adviserSales).setScale(2, RM);
        BigDecimal factor = BigDecimal.valueOf(effectiveRatePercent).divide(BigDecimal.valueOf(100), 8, RM);
        return ventas.multiply(factor).setScale(MONEY_SCALE, RM).doubleValue();
    }

    @Override
    public List<Double> computeMonthlyCommissionsForAdviser(Long storeId, Adviser adviser, int year) {
        List<Double> out = new ArrayList<>(12);
        LocalDate yesterday = LocalDate.now(clock).minusDays(1);
        for (int month = 1; month <= 12; month++) {
            LocalDate lastDay = LocalDate.of(year, month, 1).with(TemporalAdjusters.lastDayOfMonth());
            LocalDate cutoff = lastDay.isBefore(yesterday) ? lastDay : yesterday;
            double storeAch = computeStoreGoalAchievementPercent(storeId, year, month, cutoff);
            double sales = monthSales(adviser, year, month);
            out.add(computeCommission(storeId, sales, storeAch));
        }
        return out;
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private static double monthSales(Adviser adviser, int year, int month) {
        if (adviser.getMonthlySummaries() == null) return 0.0;
        return adviser.getMonthlySummaries().stream()
                .filter(s -> s.getYear() == year && s.getMonth() == month)
                .mapToDouble(MonthlySummary::getTotalSales)
                .findFirst()
                .orElse(0.0);
    }

    private static double round(double value, int scale) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return 0.0;
        return BigDecimal.valueOf(value).setScale(scale, RM).doubleValue();
    }
}
