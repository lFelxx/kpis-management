package com.fcastro.backend_kpis_management.services.impl;

import com.fcastro.backend_kpis_management.util.Growth;
import com.fcastro.backend_kpis_management.model.dto.metrics.AdviserPartialWeekGrowthInfo;
import com.fcastro.backend_kpis_management.model.dto.metrics.BestAdviserInfo;
import com.fcastro.backend_kpis_management.model.dto.metrics.DashboardMetricsResponse;
import com.fcastro.backend_kpis_management.model.dto.metrics.DailyPulseDay;
import com.fcastro.backend_kpis_management.model.entities.DailyBudgetDistribution;
import com.fcastro.backend_kpis_management.repositories.BudgetTemplateRepository;
import com.fcastro.backend_kpis_management.repositories.DailyBudgetDistributionRepository;
import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.model.entities.AdviserSalesReport;
import com.fcastro.backend_kpis_management.model.entities.MonthlySummary;
import com.fcastro.backend_kpis_management.model.entities.Sale;
import com.fcastro.backend_kpis_management.model.enums.TeamRole;
import com.fcastro.backend_kpis_management.repositories.AdviserRepository;
import com.fcastro.backend_kpis_management.repositories.AdviserSalesReportRepository;
import com.fcastro.backend_kpis_management.repositories.MonthlySummaryRepository;
import com.fcastro.backend_kpis_management.repositories.SaleRepository;
import com.fcastro.backend_kpis_management.services.CommissionService;
import com.fcastro.backend_kpis_management.services.GoalResolver;
import com.fcastro.backend_kpis_management.services.MetricsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MetricsServiceImpl implements MetricsService {

    private final AdviserRepository adviserRepository;
    private final AdviserSalesReportRepository adviserSalesReportRepository;
    private final MonthlySummaryRepository monthlySummaryRepository;
    private final CommissionService commissionService;
    private final SaleRepository saleRepository;
    private final GoalResolver goalResolver;
    private final Clock clock;
    private final BudgetTemplateRepository budgetTemplateRepository;
    private final DailyBudgetDistributionRepository dailyBudgetRepository;

    @Override
    public List<DailyPulseDay> getDailyPulse(Long storeId, int year, int month) {
        LocalDate first = LocalDate.of(year, month, 1);
        LocalDate last = first.with(TemporalAdjusters.lastDayOfMonth());
        Map<LocalDate, Double> sales = saleRepository.sumByStoreAndDay(storeId, first, last).stream()
                .collect(Collectors.toMap(SaleRepository.StoreDay::date, d -> d.amount() == null ? 0.0 : d.amount()));
        Map<LocalDate, Double> budget = budgetTemplateRepository.findByStoreIdAndYearAndMonth(storeId, year, month)
                .map(t -> dailyBudgetRepository.findByBudgetTemplateIdOrderByDateAsc(t.getId()).stream()
                        .collect(Collectors.toMap(DailyBudgetDistribution::getDate,
                                d -> d.getDailyAmount() == null ? 0.0 : d.getDailyAmount(), Double::sum)))
                .orElse(Map.of());
        return first.datesUntil(last.plusDays(1))
                .map(d -> new DailyPulseDay(d, sales.getOrDefault(d, 0.0), budget.getOrDefault(d, 0.0)))
                .toList();
    }

    @Override
    public DashboardMetricsResponse getDashboardMetrics(Long storeId, int year, int month, LocalDate cutoffDate) {
        List<Adviser> activeAdvisers = adviserRepository.findActiveSellingByStore(storeId, TeamRole.NON_SELLING);

        if (activeAdvisers.isEmpty()) {
            return new DashboardMetricsResponse(
                    0.0, 0.0, 0, 0.0, 0.0, null, null, null,
                    0.0, 0.0, 0.0, List.of());
        }

        List<MonthlySummary> monthlySummaries = monthlySummaryRepository.findByStoreAndYearAndMonth(storeId, year, month);
        Map<Long, Double> uptByAdviserId = buildUptMap(storeId, year, month);

        // §9.1: el total de la tienda incluye a inactivos y roles que no venden; promedio y ranking, no
        Double totalSales = monthlySummaries.stream().mapToDouble(MonthlySummary::getTotalSales).sum();
        Double totalGoal = goalResolver.storeUpToDate(storeId, activeAdvisers, year, month, cutoffDate);
        Double goalAchievement = totalGoal > 0
                ? commissionService.computeStoreGoalAchievementPercent(storeId, year, month, cutoffDate)
                : 0.0;

        Set<Long> sellingIds = activeAdvisers.stream().map(Adviser::getId).collect(Collectors.toSet());
        List<MonthlySummary> activeAdviserSummaries = monthlySummaries.stream()
                .filter(s -> s.getAdviser() != null && sellingIds.contains(s.getAdviser().getId()))
                .toList();
        Double averageSales = activeAdviserSummaries.stream().mapToDouble(MonthlySummary::getTotalSales).sum()
                / activeAdvisers.size();

        Map<Long, Double> goalsByAdviser = goalResolver.upToDate(storeId, activeAdvisers, year, month, cutoffDate);

        BestAdviserInfo bestAdviser = findBestByGoalAchievement(activeAdviserSummaries, uptByAdviserId, goalsByAdviser);
        BestAdviserInfo bestUptAdviser = findBestByUpt(activeAdviserSummaries, uptByAdviserId, goalsByAdviser);
        BestAdviserInfo worstAdviser = findWorstByGoalAchievement(activeAdviserSummaries, uptByAdviserId, goalsByAdviser);

        PartialWeekTotals partialWeek = computePartialWeekComparisons(activeAdvisers);

        return new DashboardMetricsResponse(
                totalSales, totalGoal, activeAdvisers.size(),
                goalAchievement, averageSales,
                bestAdviser, bestUptAdviser, worstAdviser,
                partialWeek.storeCurrent(), partialWeek.storePrevious(),
                partialWeek.storeGrowthPercent(), partialWeek.adviserRows());
    }

    // ─── Ranking de asesores ─────────────────────────────────────────────────

    private BestAdviserInfo findBestByGoalAchievement(List<MonthlySummary> summaries, Map<Long, Double> uptByAdviserId, Map<Long, Double> goalsByAdviser) {
        return summaries.stream()
                .map(s -> toAdviserInfo(s, uptByAdviserId, goalsByAdviser))
                .max((a, b) -> {
                    int cmp = Double.compare(a.goalAchievement(), b.goalAchievement());
                    if (Math.abs(a.goalAchievement() - b.goalAchievement()) < 0.01) {
                        return Double.compare(a.upt(), b.upt());
                    }
                    return cmp;
                })
                .orElse(null);
    }

    private BestAdviserInfo findBestByUpt(List<MonthlySummary> summaries, Map<Long, Double> uptByAdviserId, Map<Long, Double> goalsByAdviser) {
        return summaries.stream()
                .map(s -> toAdviserInfo(s, uptByAdviserId, goalsByAdviser))
                .filter(info -> info.upt() > 0.0)
                .max((a, b) -> {
                    int cmp = Double.compare(a.upt(), b.upt());
                    return cmp != 0 ? cmp : Double.compare(a.goalAchievement(), b.goalAchievement());
                })
                .orElse(null);
    }

    private BestAdviserInfo findWorstByGoalAchievement(List<MonthlySummary> summaries, Map<Long, Double> uptByAdviserId, Map<Long, Double> goalsByAdviser) {
        return summaries.stream()
                .map(s -> toAdviserInfo(s, uptByAdviserId, goalsByAdviser))
                .filter(info -> info.totalGoal() > 0.0)
                .min((a, b) -> {
                    int cmp = Double.compare(a.goalAchievement(), b.goalAchievement());
                    if (cmp != 0) return cmp;
                    int uptCmp = Double.compare(a.upt(), b.upt());
                    return uptCmp != 0 ? uptCmp : Double.compare(a.totalSales(), b.totalSales());
                })
                .orElse(null);
    }

    private BestAdviserInfo toAdviserInfo(MonthlySummary summary, Map<Long, Double> uptByAdviserId, Map<Long, Double> goalsByAdviser) {
        Long adviserId = summary.getAdviser().getId();
        Double manualUpt = summary.getAdviser().getUpt();
        Double upt = uptByAdviserId.getOrDefault(adviserId, manualUpt != null ? manualUpt : 0.0);
        double goal = goalsByAdviser.getOrDefault(adviserId, 0.0);
        Double achievement = calculateGoalAchievement(summary.getTotalSales(), goal);
        return new BestAdviserInfo(
                adviserId,
                summary.getAdviser().getName(),
                summary.getTotalSales(),
                goal,
                achievement,
                upt);
    }

    // ─── UPT desde CSV ───────────────────────────────────────────────────────

    private Map<Long, Double> buildUptMap(Long storeId, int year, int month) {
        return adviserSalesReportRepository.findByStoreAndYearAndMonthExcludingRoles(storeId, year, month, TeamRole.NON_SELLING).stream()
                .collect(Collectors.toMap(
                        r -> r.getAdviser().getId(),
                        AdviserSalesReport::getUpt,
                        (a, b) -> a));
    }

    // ─── Crecimiento parcial de semana (desde Sale) ──────────────────────────

    private PartialWeekTotals computePartialWeekComparisons(List<Adviser> activeAdvisers) {
        LocalDate today      = LocalDate.now(clock);
        LocalDate weekStart  = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate prevStart  = weekStart.minusWeeks(1);
        LocalDate prevEnd    = today.minusWeeks(1);

        double storeCurrent  = 0.0;
        double storePrevious = 0.0;
        List<AdviserPartialWeekGrowthInfo> rows = new ArrayList<>();

        for (Adviser adviser : activeAdvisers) {
            double cur  = sumSalesInRange(adviser, weekStart, today);
            double prev = sumSalesInRange(adviser, prevStart, prevEnd);
            storeCurrent  += cur;
            storePrevious += prev;
            rows.add(new AdviserPartialWeekGrowthInfo(adviser.getId(), cur, prev, Growth.percent(prev, cur)));
        }

        return new PartialWeekTotals(storeCurrent, storePrevious, Growth.percent(storePrevious, storeCurrent), List.copyOf(rows));
    }

    private double sumSalesInRange(Adviser adviser, LocalDate from, LocalDate to) {
        List<Sale> sales = saleRepository.findByAdviserAndSaleDateBetween(adviser, from, to);
        return sales.stream().mapToDouble(s -> s.getAmount() != null ? s.getAmount() : 0.0).sum();
    }

    // ─── Utilidades ──────────────────────────────────────────────────────────

    private Double calculateGoalAchievement(Double totalSales, Double goal) {
        if (goal == null || goal <= 0) return 0.0;
        return totalSales != null ? (totalSales / goal) * 100 : 0.0;
    }

    private record PartialWeekTotals(
            double storeCurrent,
            double storePrevious,
            double storeGrowthPercent,
            List<AdviserPartialWeekGrowthInfo> adviserRows) {}
}
