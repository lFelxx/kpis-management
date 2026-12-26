package com.fcastro.backend_kpis_management.services;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import com.fcastro.backend_kpis_management.model.dto.metrics.BestAdviserInfo;
import com.fcastro.backend_kpis_management.model.dto.metrics.DashboardMetricsResponse;
import com.fcastro.backend_kpis_management.model.dto.overview.OverviewResponse;
import com.fcastro.backend_kpis_management.model.dto.overview.OverviewResponse.AdviserRef;
import com.fcastro.backend_kpis_management.model.dto.overview.OverviewResponse.StoreOverview;
import com.fcastro.backend_kpis_management.model.dto.overview.OverviewResponse.StoreRef;
import com.fcastro.backend_kpis_management.model.dto.overview.OverviewResponse.TopProduct;
import com.fcastro.backend_kpis_management.model.dto.overview.OverviewResponse.Totals;
import com.fcastro.backend_kpis_management.model.dto.overview.OverviewResponse.ZoneOverview;
import com.fcastro.backend_kpis_management.model.dto.prediction.StoreClosingResponse;
import com.fcastro.backend_kpis_management.model.entities.Store;
import com.fcastro.backend_kpis_management.model.entities.WeeklyTopProduct;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;
import com.fcastro.backend_kpis_management.repositories.WeeklyTopProductRepository;
import com.fcastro.backend_kpis_management.security.StoreAccessService;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;

import lombok.RequiredArgsConstructor;

/**
 * Dashboard central (spec §7.2). Reutiliza el dashboard de cada tienda (MetricsService) y su proyección
 * (PredictionService); aquí solo se suma por zona y empresa. Los filtros zoneId/storeIds se intersectan con
 * las tiendas visibles: lo que queda fuera se descarta en silencio (no 403), igual que un filtro sin resultados.
 */
@Service
@RequiredArgsConstructor
public class OverviewService {

    /** Orden de la confianza del ML, de peor a mejor. */
    private static final List<String> CONFIDENCE = List.of("low", "medium", "high");

    private final StoreAccessService storeAccess;
    private final StoreRepository storeRepository;
    private final WeeklyTopProductRepository weeklyTopProductRepository;
    private final MetricsService metricsService;
    private final PredictionService predictionService;
    private final AppConfigService appConfigService;

    public OverviewResponse overview(UserDetailsImpl user, int year, int month, LocalDate cutoffDate,
                                     Long zoneId, Collection<Long> storeIds) {
        Set<Long> visible = storeAccess.visibleStoreIds(user);
        List<Long> ids = visible.stream().filter(id -> storeIds == null || storeIds.isEmpty() || storeIds.contains(id)).toList();
        List<Store> stores = ids.isEmpty() ? List.of() : storeRepository.findWithZoneByIdIn(ids).stream()
                .filter(s -> zoneId == null || zoneId.equals(s.getZone().getId()))
                .sorted(Comparator.comparing(Store::getName))
                .toList();

        Map<Long, StoreClosingResponse> closings = predictionService.predictStoreClosings(
                stores.stream().map(Store::getId).toList(), year, month);

        Map<Long, DashboardMetricsResponse> dashboards = new LinkedHashMap<>();
        List<StoreOverview> rows = new ArrayList<>();
        for (Store s : stores) {
            DashboardMetricsResponse d = metricsService.getDashboardMetrics(s.getId(), year, month, cutoffDate);
            dashboards.put(s.getId(), d);
            StoreClosingResponse c = closings.get(s.getId());
            Totals t = c == null
                    ? new Totals(d.totalSales(), d.totalGoal(), d.goalAchievement(), null, null, null, null, 1)
                    : new Totals(d.totalSales(), d.totalGoal(), d.goalAchievement(), c.projectedStoreSales(),
                            c.storeGoal(), c.projectedAchievementPct(), c.confidence(), 0);
            rows.add(new StoreOverview(s.getId(), s.getName(), s.getZone().getId(), s.getZone().getName(), t,
                    c == null ? null : c.riskLevel(), appConfigService.commissionThresholdPct(s.getId())));
        }

        List<StoreOverview> ranking = rows.stream()
                .sorted(Comparator.comparingDouble((StoreOverview r) -> r.totals().achievementPct()).reversed())
                .toList();
        List<StoreOverview> atRisk = ranking.stream()
                .filter(r -> r.totals().projectedAchievementPct() != null
                        && r.totals().projectedAchievementPct() < r.commissionThresholdPct())
                .toList();

        Map<Long, List<StoreOverview>> byZone = rows.stream().collect(Collectors.groupingBy(StoreOverview::zoneId, LinkedHashMap::new, Collectors.toList()));
        Map<Long, Map<String, Integer>> topByZone = zoneTopProducts(stores, year, month);
        List<ZoneOverview> zones = byZone.values().stream()
                .map(zs -> zone(zs, dashboards, topByZone.getOrDefault(zs.get(0).zoneId(), Map.of())))
                .sorted(Comparator.comparing(ZoneOverview::zoneName))
                .toList();

        Totals company = sum(rows.stream().map(StoreOverview::totals).toList());
        return new OverviewResponse(year, month, cutoffDate, company, zones, ranking, atRisk);
    }

    private static ZoneOverview zone(List<StoreOverview> stores, Map<Long, DashboardMetricsResponse> dashboards,
                                     Map<String, Integer> topQty) {
        StoreOverview first = stores.get(0);
        StoreRef bestStore = stores.stream()
                .max(Comparator.comparingDouble(s -> s.totals().achievementPct()))
                .map(s -> new StoreRef(s.storeId(), s.storeName(), s.totals().achievementPct()))
                .orElse(null);
        AdviserRef bestAdviser = stores.stream()
                .filter(s -> dashboards.get(s.storeId()).bestAdviser() != null)
                .map(s -> {
                    BestAdviserInfo a = dashboards.get(s.storeId()).bestAdviser();
                    return new AdviserRef(a.adviserId(), a.adviserName(), s.storeId(), s.storeName(), a.totalSales(), a.goalAchievement());
                })
                .max(Comparator.comparingDouble(AdviserRef::goalAchievement))
                .orElse(null);
        TopProduct top = topQty.entrySet().stream()
                .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey(Comparator.reverseOrder())))
                .map(e -> new TopProduct(e.getKey(), e.getValue()))
                .orElse(null);
        return new ZoneOverview(first.zoneId(), first.zoneName(), sum(stores.stream().map(StoreOverview::totals).toList()),
                bestStore, bestAdviser, top);
    }

    /** Suma de las partes; la proyección solo si todas la tienen, y la confianza es la peor. */
    static Totals sum(List<Totals> parts) {
        double sales = parts.stream().mapToDouble(Totals::sales).sum();
        double goal = parts.stream().mapToDouble(Totals::goalToDate).sum();
        int missing = parts.stream().mapToInt(Totals::storesWithoutProjection).sum();
        if (missing > 0 || parts.isEmpty()) {
            return new Totals(sales, goal, pct(sales, goal), null, null, null, null, missing);
        }
        double projected = parts.stream().mapToDouble(Totals::projectedSales).sum();
        double monthGoal = parts.stream().mapToDouble(Totals::monthGoal).sum();
        String confidence = parts.stream().map(Totals::confidence)
                .min(Comparator.comparingInt(CONFIDENCE::indexOf)).orElse(null);
        return new Totals(sales, goal, pct(sales, goal), projected, monthGoal, pct(projected, monthGoal), confidence, 0);
    }

    /** Mismo redondeo que el % de cumplimiento de la tienda (CommissionServiceImpl: 2 decimales, HALF_UP). */
    private static double pct(double value, double goal) {
        if (goal <= 0) return 0.0;
        return BigDecimal.valueOf(value / goal * 100.0).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    /**
     * Producto top por zona: suma de qty por SKU de los weekly_top_product de sus tiendas en las semanas del mes.
     * Semanas del mes = toda semana ISO (año basado en semana + número, como las guarda WeeklyTopProductService)
     * que contenga al menos un día del mes.
     */
    private Map<Long, Map<String, Integer>> zoneTopProducts(List<Store> stores, int year, int month) {
        if (stores.isEmpty()) return Map.of();
        Map<Long, Long> zoneByStore = stores.stream().collect(Collectors.toMap(Store::getId, s -> s.getZone().getId()));
        LocalDate first = LocalDate.of(year, month, 1);
        Map<Integer, Set<Integer>> weeksByYear = first.datesUntil(first.plusMonths(1))
                .collect(Collectors.groupingBy(d -> d.get(WeekFields.ISO.weekBasedYear()), TreeMap::new,
                        Collectors.mapping(d -> d.get(WeekFields.ISO.weekOfWeekBasedYear()), Collectors.toSet())));

        Map<Long, Map<String, Integer>> out = new LinkedHashMap<>();
        weeksByYear.forEach((weekYear, weeks) -> {
            for (WeeklyTopProduct w : weeklyTopProductRepository.findByStoreIdInAndYearAndWeekNumberIn(zoneByStore.keySet(), weekYear, weeks)) {
                out.computeIfAbsent(zoneByStore.get(w.getStore().getId()), z -> new TreeMap<>()).merge(w.getSku(), w.getQty(), Integer::sum);
            }
        });
        return out;
    }

    // ─── Export Excel ───────────────────────────────────────────────────────

    public byte[] toExcel(OverviewResponse r) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet zonas = wb.createSheet("Zonas");
            header(zonas, "Zona", "Venta", "Meta a la fecha", "% cumplimiento", "Proyección", "Meta del mes",
                    "% proyectado", "Confianza", "Mejor tienda", "Mejor asesor", "Producto top", "Unidades");
            int i = 1;
            for (ZoneOverview z : r.zones()) {
                Row row = totals(zonas.createRow(i++), z.zoneName(), z.totals());
                text(row, 8, z.bestStore() == null ? null : z.bestStore().storeName());
                text(row, 9, z.bestAdviser() == null ? null : z.bestAdviser().adviserName() + " (" + z.bestAdviser().storeName() + ")");
                text(row, 10, z.topProduct() == null ? null : z.topProduct().sku());
                if (z.topProduct() != null) row.createCell(11).setCellValue(z.topProduct().qty());
            }
            totals(zonas.createRow(i), "Total empresa", r.company());

            Sheet ranking = wb.createSheet("Ranking");
            header(ranking, "#", "Tienda", "Zona", "Venta", "Meta a la fecha", "% cumplimiento", "Proyección",
                    "% proyectado", "Confianza", "Riesgo");
            i = 1;
            for (StoreOverview s : r.storeRanking()) {
                Row row = ranking.createRow(i);
                row.createCell(0).setCellValue(i++);
                text(row, 1, s.storeName());
                text(row, 2, s.zoneName());
                Totals t = s.totals();
                row.createCell(3).setCellValue(t.sales());
                row.createCell(4).setCellValue(t.goalToDate());
                row.createCell(5).setCellValue(t.achievementPct());
                number(row, 6, t.projectedSales());
                number(row, 7, t.projectedAchievementPct());
                text(row, 8, t.confidence());
                text(row, 9, s.riskLevel());
            }
            for (Sheet sh : List.of(zonas, ranking)) {
                for (int c = 0; c < sh.getRow(0).getLastCellNum(); c++) sh.autoSizeColumn(c);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void header(Sheet sheet, String... titles) {
        Row row = sheet.createRow(0);
        for (int c = 0; c < titles.length; c++) row.createCell(c).setCellValue(titles[c]);
    }

    private static Row totals(Row row, String name, Totals t) {
        text(row, 0, name);
        row.createCell(1).setCellValue(t.sales());
        row.createCell(2).setCellValue(t.goalToDate());
        row.createCell(3).setCellValue(t.achievementPct());
        number(row, 4, t.projectedSales());
        number(row, 5, t.monthGoal());
        number(row, 6, t.projectedAchievementPct());
        text(row, 7, t.confidence());
        return row;
    }

    private static void number(Row row, int col, Double value) {
        if (value != null) row.createCell(col).setCellValue(value);
    }

    private static void text(Row row, int col, String value) {
        row.createCell(col).setCellValue(Objects.requireNonNullElse(value, ""));
    }
}
