package com.fcastro.backend_kpis_management.services.impl;

import com.fcastro.backend_kpis_management.util.MonthWindow;
import com.fcastro.backend_kpis_management.client.MlServiceClient;
import com.fcastro.backend_kpis_management.exceptions.ResourceNotFoundException;
import com.fcastro.backend_kpis_management.model.dto.budget.DailyDistributionResponse;
import com.fcastro.backend_kpis_management.model.dto.prediction.*;
import com.fcastro.backend_kpis_management.model.enums.TeamRole;
import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.model.entities.MonthlySummary;
import com.fcastro.backend_kpis_management.repositories.AdviserRepository;
import com.fcastro.backend_kpis_management.repositories.MonthlySummaryRepository;
import com.fcastro.backend_kpis_management.repositories.SaleRepository;
import com.fcastro.backend_kpis_management.services.AdviserService;
import com.fcastro.backend_kpis_management.services.BudgetTemplateService;
import com.fcastro.backend_kpis_management.services.GoalResolver;
import com.fcastro.backend_kpis_management.services.PredictionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PredictionServiceImpl implements PredictionService {

    private final AdviserRepository adviserRepository;
    private final AdviserService adviserService;
    private final MonthlySummaryRepository monthlySummaryRepository;
    private final SaleRepository saleRepository;
    private final BudgetTemplateService budgetTemplateService;
    private final MlServiceClient mlServiceClient;
    private final GoalResolver goalResolver;
    private final Clock clock;

    // ── Predicción de cierre por asesor ──────────────────────────────────────

    @Override
    public ClosingPredictionResponse predictClosingForAdviser(Long storeId, Long adviserId, int year, int month) {
        return mlServiceClient.predictClosing(closingRequest(storeId, adviserId, year, month));
    }

    private ClosingPredictionRequest closingRequest(Long storeId, Long adviserId, int year, int month) {
        Adviser adviser = adviserService.requireReadable(storeId, adviserId);
        MonthWindow window = monthWindow(LocalDate.now(clock), year, month);
        Batch data = load(storeId, List.of(adviser), year, month, window);
        List<DailySaleDto> currentSales = data.current(adviserId);
        return new ClosingPredictionRequest(
                adviserId,
                fullName(adviser),
                year, month,
                window.elapsedDays(),
                window.last().getDayOfMonth(),
                sumSales(currentSales),
                goalResolver.fullMonth(storeId, adviser, year, month),
                currentSales,
                data.history(adviserId),
                data.budget(adviserId)
        );
    }

    // ── Detección de riesgo por asesor ────────────────────────────────────────

    @Override
    public RiskDetectionResponse detectRiskForAdviser(Long storeId, Long adviserId, int year, int month) {
        return mlServiceClient.detectRisk(riskRequest(storeId, adviserId, year, month));
    }

    private RiskDetectionRequest riskRequest(Long storeId, Long adviserId, int year, int month) {
        Adviser adviser = adviserService.requireReadable(storeId, adviserId);
        MonthWindow window = monthWindow(LocalDate.now(clock), year, month);
        Batch data = load(storeId, List.of(adviser), year, month, window);
        return new RiskDetectionRequest(
                adviserId,
                fullName(adviser),
                window.elapsedDays(),
                window.last().getDayOfMonth(),
                sumSales(data.current(adviserId)),
                goalResolver.fullMonth(storeId, adviser, year, month),
                data.history(adviserId),
                data.budget(adviserId)
        );
    }

    // ── Proyección de cierre de tienda ────────────────────────────────────────

    @Override
    public StoreClosingResponse predictStoreClosing(Long storeId, int year, int month) {
        return mlServiceClient.predictStoreClosing(storeClosingRequest(storeId, year, month));
    }

    @Override
    public Map<Long, StoreClosingResponse> predictStoreClosings(Collection<Long> storeIds, int year, int month) {
        // JPA en este hilo (sesión/transacción del request); solo las llamadas HTTP al ML van en paralelo
        Map<Long, StoreClosingRequest> requests = new LinkedHashMap<>();
        storeIds.forEach(id -> requests.put(id, storeClosingRequest(id, year, month)));
        return requests.isEmpty() ? Map.of() : mlServiceClient.predictStoreClosings(requests);
    }

    private StoreClosingRequest storeClosingRequest(Long storeId, int year, int month) {
        MonthWindow window = monthWindow(LocalDate.now(clock), year, month);

        List<Adviser> activeAdvisers = adviserRepository.findActiveSellingByStore(storeId, TeamRole.NON_SELLING);
        Map<Long, Double> goals = goalResolver.fullMonth(storeId, activeAdvisers, year, month);
        double storeGoal = goals.values().stream().mapToDouble(Double::doubleValue).sum();

        Batch data = load(storeId, activeAdvisers, year, month, window);
        List<AdviserInputDto> adviserInputs = activeAdvisers.stream()
                .map(adviser -> new AdviserInputDto(
                        adviser.getId(),
                        fullName(adviser),
                        sumSales(data.current(adviser.getId())),
                        goals.getOrDefault(adviser.getId(), 0.0),
                        data.history(adviser.getId()),
                        data.budget(adviser.getId())))
                .toList();

        return new StoreClosingRequest(
                year, month,
                window.elapsedDays(),
                window.last().getDayOfMonth(),
                storeGoal,
                adviserInputs
        );
    }

    // ── Patrones de ventas por asesor ─────────────────────────────────────────

    @Override
    public PatternResponse analyzePatternsForAdviser(Long storeId, Long adviserId) {
        return mlServiceClient.analyzePatterns(patternRequest(storeId, adviserId));
    }

    private PatternRequest patternRequest(Long storeId, Long adviserId) {
        Adviser adviser = adviserService.requireReadable(storeId, adviserId);
        LocalDate today = LocalDate.now(clock);
        Batch data = load(storeId, List.of(adviser), today.getYear(), today.getMonthValue(), monthWindow(today, today.getYear(), today.getMonthValue()));
        return new PatternRequest(adviserId, data.history(adviserId));
    }

    // ── Insight de IA por asesor ──────────────────────────────────────────────

    @Override
    public AdviserInsightResponse getAdviserInsight(Long storeId, Long adviserId, int year, int month) {
        ClosingPredictionRequest closingReq = closingRequest(storeId, adviserId, year, month);
        RiskDetectionRequest riskReq = riskRequest(storeId, adviserId, year, month);
        // patrones y anomalías son opcionales: si no se pueden armar o fallan, el insight sigue sin ellos
        PatternRequest patternReq = safe(() -> patternRequest(storeId, adviserId));
        AnomalyRequest anomalyReq = safe(() -> anomalyRequest(storeId, adviserId, year, month));

        MlServiceClient.InsightParts parts = mlServiceClient.fetchInsightParts(closingReq, riskReq, patternReq, anomalyReq);
        ClosingPredictionResponse closing = parts.closing();
        RiskDetectionResponse risk = parts.risk();
        PatternResponse patterns = parts.patterns();
        AnomalyResponse anomalies = parts.anomalies();

        // closing ya contiene adviserName implícitamente; usamos risk.adviserName() que
        // viene del campo adviser_name del ML service (ambos lo incluyen).
        return mlServiceClient.getAdviserInsight(new AdviserInsightRequest(
                adviserId,
                risk.adviserName(),
                year,
                month,
                closing.daysInMonth() - closing.daysRemaining(),
                closing.daysInMonth(),
                closing.currentSales(),
                closing.fullMonthGoal(),
                closing.projectedSales(),
                closing.projectedAchievementPct(),
                closing.confidence(),
                closing.riskLevel(),
                closing.daysRemaining(),
                closing.historicalDailyRate(),
                closing.trendMonthlyPct(),
                closing.trendDirection(),
                risk.riskScore(),
                risk.alertLevel(),
                risk.paceRatio(),
                risk.daysToAct(),
                risk.reason(),
                patterns != null ? patterns.bestDayOfWeek()   : null,
                patterns != null ? patterns.worstDayOfWeek()  : null,
                patterns != null ? patterns.bestWeekOfMonth() : null,
                anomalies != null ? anomalies.anomalyCount()  : 0
        ));
    }

    private static <T> T safe(Supplier<T> supplier) {
        try {
            return supplier.get();
        } catch (Exception e) {
            return null;
        }
    }

    // ── Detección de anomalías por asesor ─────────────────────────────────────

    @Override
    public AnomalyResponse detectAnomaliesForAdviser(Long storeId, Long adviserId, int year, int month) {
        return mlServiceClient.detectAnomalies(anomalyRequest(storeId, adviserId, year, month));
    }

    private AnomalyRequest anomalyRequest(Long storeId, Long adviserId, int year, int month) {
        Adviser adviser = adviserService.requireReadable(storeId, adviserId);
        MonthWindow window = monthWindow(LocalDate.now(clock), year, month);
        Batch data = load(storeId, List.of(adviser), year, month, window);
        return new AnomalyRequest(adviserId, data.current(adviserId), data.history(adviserId));
    }

    // ── Construcción de datos (en lote) ───────────────────────────────────────

    /** Datos de varios asesores cargados con una consulta por tabla, no una por asesor y mes. */
    private Batch load(Long storeId, List<Adviser> advisers, int year, int month, MonthWindow window) {
        List<Long> ids = advisers.stream().map(Adviser::getId).toList();
        Map<Long, List<MonthlySummary>> summaries = ids.isEmpty() ? Map.of()
                : monthlySummaryRepository
                        .findByAdviserIdInAndYearLessThanEqualOrderByAdviserIdAscYearAscMonthAsc(ids, year)
                        .stream()
                        .filter(sm -> !isCurrentMonth(sm, year, month))
                        .collect(Collectors.groupingBy(sm -> sm.getAdviser().getId()));

        // un solo rango de fechas que cubre el mes actual y todos los meses históricos
        LocalDate from = window.first();
        LocalDate to = window.cutoff();
        for (List<MonthlySummary> list : summaries.values()) {
            for (MonthlySummary sm : list) {
                MonthWindow w = MonthWindow.of(sm.getYear(), sm.getMonth(), null);
                if (w.first().isBefore(from)) from = w.first();
                if (w.last().isAfter(to)) to = w.last();
            }
        }
        Map<Long, List<SaleRepository.DailySale>> sales = ids.isEmpty() ? Map.of()
                : saleRepository.findDailySales(ids, from, to).stream()
                        .collect(Collectors.groupingBy(SaleRepository.DailySale::adviserId));

        return new Batch(window, summaries, sales, loadBudgetDays(storeId, advisers, year, month));
    }

    /** La plantilla se carga una vez por request y se filtra por asesor en memoria. */
    private List<DailyDistributionResponse> loadBudgetDays(Long storeId, List<Adviser> advisers, int year, int month) {
        if (advisers.isEmpty()) return List.of();
        try {
            return budgetTemplateService.getByYearAndMonth(storeId, year, month).days();
        } catch (ResourceNotFoundException e) {
            return List.of();
        }
    }

    private record Batch(MonthWindow window,
                         Map<Long, List<MonthlySummary>> summaries,
                         Map<Long, List<SaleRepository.DailySale>> sales,
                         List<DailyDistributionResponse> budgetDays) {

        List<DailySaleDto> current(Long adviserId) {
            return salesBetween(adviserId, window.first(), window.cutoff());
        }

        List<HistoricalMonthDto> history(Long adviserId) {
            return summaries.getOrDefault(adviserId, List.of()).stream()
                    .map(sm -> {
                        MonthWindow w = MonthWindow.of(sm.getYear(), sm.getMonth(), null);
                        return new HistoricalMonthDto(sm.getYear(), sm.getMonth(), sm.getTotalSales(), sm.getGoal(),
                                salesBetween(adviserId, w.first(), w.last()));
                    })
                    .toList();
        }

        List<DailySaleDto> budget(Long adviserId) {
            return budgetDays.stream()
                    .filter(d -> !d.excludedAdviserIds().contains(adviserId))
                    .map(d -> new DailySaleDto(d.date().toString(), d.goalPerAdviser(), d.weightPercentage()))
                    .toList();
        }

        private List<DailySaleDto> salesBetween(Long adviserId, LocalDate from, LocalDate to) {
            return sales.getOrDefault(adviserId, List.of()).stream()
                    .filter(sale -> !sale.date().isBefore(from) && !sale.date().isAfter(to))
                    .map(sale -> new DailySaleDto(sale.date().toString(), sale.amount(), 0.0))
                    .toList();
        }
    }

    // ── Utilidades ────────────────────────────────────────────────────────────

    private String fullName(Adviser adviser) {
        return adviser.getName() + " " + adviser.getLastname();
    }

    private double sumSales(List<DailySaleDto> sales) {
        return sales.stream().mapToDouble(DailySaleDto::amount).sum();
    }

    private boolean isCurrentMonth(MonthlySummary summary, int year, int month) {
        return summary.getYear() == year && summary.getMonth() == month;
    }

    /** Corte: hoy en el mes en curso, el último día en un mes pasado y la víspera del día 1 en uno futuro (sin días transcurridos). */
    private MonthWindow monthWindow(LocalDate today, int year, int month) {
        MonthWindow full = MonthWindow.of(year, month, null);
        if (today.isBefore(full.first())) return MonthWindow.of(year, month, full.first().minusDays(1));
        return MonthWindow.of(year, month, today.isAfter(full.last()) ? full.last() : today);
    }
}
