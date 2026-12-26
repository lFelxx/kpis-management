package com.fcastro.backend_kpis_management.services.impl;

import com.fcastro.backend_kpis_management.util.Growth;
import com.fcastro.backend_kpis_management.util.MonthWindow;
import com.fcastro.backend_kpis_management.util.Names;
import com.fcastro.backend_kpis_management.model.dto.salesReport.AdviserSalesReportResponse;
import com.fcastro.backend_kpis_management.model.dto.salesReport.CsvUploadResponse;
import com.fcastro.backend_kpis_management.model.dto.salesReport.SalesReportPageResponse;
import com.fcastro.backend_kpis_management.model.dto.salesReport.SalesReportSummaryResponse;
import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.model.entities.AdviserSalesReport;
import com.fcastro.backend_kpis_management.model.entities.Sale;
import com.fcastro.backend_kpis_management.model.entities.WeeklySalesComparison;
import com.fcastro.backend_kpis_management.model.entities.WeeklyTopProduct;
import com.fcastro.backend_kpis_management.model.enums.AdviserStatus;
import com.fcastro.backend_kpis_management.model.enums.TeamRole;
import com.fcastro.backend_kpis_management.repositories.AdviserRepository;
import com.fcastro.backend_kpis_management.repositories.AdviserSalesReportRepository;
import com.fcastro.backend_kpis_management.repositories.SaleRepository;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;
import com.fcastro.backend_kpis_management.exceptions.BusinessException;
import com.fcastro.backend_kpis_management.repositories.WeeklySalesComparisonRepository;
import com.fcastro.backend_kpis_management.services.AdviserSalesReportService;
import com.fcastro.backend_kpis_management.services.MonthlySummaryService;
import com.fcastro.backend_kpis_management.services.WeeklyTopProductService;
import com.fcastro.backend_kpis_management.util.SalesCsvParser;
import com.fcastro.backend_kpis_management.util.SalesCsvParser.CsvRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdviserSalesReportServiceImpl implements AdviserSalesReportService {

    private final SalesCsvParser csvParser;
    private final AdviserSalesReportRepository salesReportRepository;
    private final WeeklySalesComparisonRepository weeklyComparisonRepository;
    private final WeeklyTopProductService weeklyTopProductService;
    private final AdviserRepository adviserRepository;
    private final MonthlySummaryService monthlySummaryService;
    private final SaleRepository saleRepository;
    private final StoreRepository storeRepository;

    @Override
    @Transactional
    public CsvUploadResponse processCsvReport(Long storeId, MultipartFile file) {
        List<CsvRow> rows = parseFile(file);
        requireSameStore(storeId, rows); // antes de escribir nada
        Map<String, Optional<Adviser>> adviserByVendor = matchVendors(storeId, rows);

        MonthlyResult monthly = processMonthlyReports(rows, adviserByVendor);
        processWeeklyComparisons(rows, adviserByVendor);
        weeklyTopProductService.storeCurrentWeekTop(storeId, rows);

        return CsvUploadResponse.builder()
                .processedCount(monthly.processedCount())
                .unmatchedVendors(monthly.unmatchedVendors())
                .inactiveAdvisers(monthly.inactiveAdvisers())
                .build();
    }

    @Override
    public SalesReportPageResponse getByYearAndMonth(Long storeId, int year, int month) {
        List<AdviserSalesReportResponse> advisers = salesReportRepository
                .findByStoreAndYearAndMonthExcludingRoles(storeId, year, month, TeamRole.NON_SELLING)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());

        WeeklyTopProduct topProduct = weeklyTopProductService.getLatestForMonth(storeId, year, month).orElse(null);

        return new SalesReportPageResponse(advisers, computeSummary(advisers, topProduct));
    }

    // ─── Procesamiento mensual ────────────────────────────────────────────────

    /**
     * Inactivos y roles que hoy no venden también se procesan (§10.2): sus ventas cuentan en el
     * total de la tienda; ranking, promedio y comisión los excluyen por su cuenta.
     */
    private MonthlyResult processMonthlyReports(List<CsvRow> rows, Map<String, Optional<Adviser>> adviserByVendor) {
        Map<GroupKey, List<CsvRow>> rowsByGroup = groupByVendorAndPeriod(rows);
        List<String> unmatchedVendors = new ArrayList<>();
        Set<String> inactiveAdvisers = new LinkedHashSet<>();
        int processed = 0;

        for (Map.Entry<GroupKey, List<CsvRow>> entry : rowsByGroup.entrySet()) {
            GroupKey key = entry.getKey();
            Optional<Adviser> adviserOpt = adviserByVendor.get(key.vendorName());

            if (adviserOpt.isEmpty()) {
                unmatchedVendors.add(key.vendorName());
                continue;
            }

            Adviser adviser = adviserOpt.get();
            if (adviser.getStatus() != AdviserStatus.ACTIVE) {
                inactiveAdvisers.add(adviser.getName() + " " + adviser.getLastname());
            }
            upsertMonthlyReport(adviser, key.year(), key.month(), entry.getValue());
            processed++;
        }

        return new MonthlyResult(processed, unmatchedVendors, List.copyOf(inactiveAdvisers));
    }

    private void upsertMonthlyReport(Adviser adviser, int year, int month, List<CsvRow> rows) {
        // Las notas crédito no son facturas de venta; sus unidades ya vienen en negativo
        int invoiceCount  = (int) rows.stream().filter(r -> !r.creditNote()).map(CsvRow::invoiceNumber).distinct().count();
        int unitsSold     = rows.stream().mapToInt(CsvRow::qty).sum();
        double grossSales = Math.floor(rows.stream().mapToDouble(CsvRow::grossAmount).sum());
        double netSales   = Math.floor(rows.stream().mapToDouble(CsvRow::netAmount).sum());
        double upt        = invoiceCount > 0 ? (double) unitsSold / invoiceCount : 0.0;
        StarProduct starProduct = starProductFrom(rows);

        AdviserSalesReport report = salesReportRepository
                .findByAdviserIdAndYearAndMonth(adviser.getId(), year, month)
                .orElseGet(() -> newMonthlyReport(adviser, year, month));

        report.setInvoiceCount(invoiceCount);
        report.setUnitsSold(unitsSold);
        report.setUpt(upt);
        report.setGrossSales(grossSales);
        report.setNetSales(netSales);
        report.setStarProductSku(starProduct != null ? starProduct.sku() : null);
        report.setStarProductQty(starProduct != null ? starProduct.qty() : null);

        salesReportRepository.save(report);
        monthlySummaryService.updateTotalSalesByAdviser(adviser.getId(), year, month, netSales);
        upsertDailySales(adviser, year, month, rows);
    }

    private AdviserSalesReport newMonthlyReport(Adviser adviser, int year, int month) {
        AdviserSalesReport report = new AdviserSalesReport();
        report.setAdviser(adviser);
        report.setYear(year);
        report.setMonth(month);
        return report;
    }

    // ─── Sales diarias desde CSV ──────────────────────────────────────────────

    /**
     * Reemplaza las Sale del mes por las del CSV.
     * Agrupa los rows por fecha y crea una Sale por día con el neto acumulado.
     * El CSV es fuente de verdad; las entradas manuales previas se descartan.
     */
    private void upsertDailySales(Adviser adviser, int year, int month, List<CsvRow> rows) {
        MonthWindow window = MonthWindow.of(year, month, null);
        LocalDate firstDay = window.first();
        LocalDate lastDay  = window.last();

        saleRepository.deleteByAdviserAndSaleDateBetween(adviser, firstDay, lastDay);

        Map<LocalDate, Double> netByDay = rows.stream()
                .collect(Collectors.groupingBy(CsvRow::saleDate,
                         Collectors.summingDouble(CsvRow::netAmount)));

        List<Sale> dailySales = netByDay.entrySet().stream()
                .map(e -> buildSale(adviser, e.getKey(), Math.floor(e.getValue())))
                .collect(Collectors.toList());

        saleRepository.saveAll(dailySales);
    }

    private Sale buildSale(Adviser adviser, LocalDate date, double amount) {
        Sale sale = new Sale();
        sale.setAdviser(adviser);
        sale.setSaleDate(date);
        sale.setAmount(amount);
        return sale;
    }

    // ─── Procesamiento semanal WoW ────────────────────────────────────────────

    private void processWeeklyComparisons(List<CsvRow> rows, Map<String, Optional<Adviser>> adviserByVendor) {
        rows.stream()
                .collect(Collectors.groupingBy(CsvRow::vendor))
                .forEach((vendor, vendorRows) ->
                        adviserByVendor.get(vendor).ifPresent(adviser -> upsertWeeklyComparisons(adviser, vendorRows)));
    }

    private void upsertWeeklyComparisons(Adviser adviser, List<CsvRow> rows) {
        WeekFields iso = WeekFields.ISO;

        Map<WeekKey, List<CsvRow>> rowsByWeek = rows.stream()
                .collect(Collectors.groupingBy(r -> new WeekKey(
                        r.saleDate().get(iso.weekBasedYear()),
                        r.saleDate().get(iso.weekOfWeekBasedYear())
                )));

        List<WeekKey> sortedWeeks = rowsByWeek.keySet().stream()
                .sorted(Comparator.comparing(WeekKey::isoYear).thenComparing(WeekKey::weekNumber))
                .toList();

        for (int i = 0; i < sortedWeeks.size(); i++) {
            WeekKey key = sortedWeeks.get(i);
            List<CsvRow> weekRows = rowsByWeek.get(key);
            boolean isCurrentWeek = (i == sortedWeeks.size() - 1);

            double currentSales  = Math.floor(weekRows.stream().mapToDouble(CsvRow::netAmount).sum());
            double previousSales = 0.0;

            if (i > 0) {
                List<CsvRow> prevWeekRows = rowsByWeek.get(sortedWeeks.get(i - 1));
                if (isCurrentWeek) {
                    // Comparación justa: la semana anterior solo hasta el mismo día de semana
                    // que el último día con datos en la semana actual.
                    // Ej: si hoy es miércoles, compara lun-mié actual vs lun-mié anterior.
                    int maxDayOfWeek = weekRows.stream()
                            .mapToInt(r -> r.saleDate().getDayOfWeek().getValue())
                            .max()
                            .orElse(7);
                    previousSales = Math.floor(prevWeekRows.stream()
                            .filter(r -> r.saleDate().getDayOfWeek().getValue() <= maxDayOfWeek)
                            .mapToDouble(CsvRow::netAmount).sum());
                } else {
                    previousSales = Math.floor(prevWeekRows.stream().mapToDouble(CsvRow::netAmount).sum());
                }
            }

            WeeklySalesComparison wsc = weeklyComparisonRepository
                    .findByAdviserIdAndYearAndWeekNumber(adviser.getId(), key.isoYear(), key.weekNumber())
                    .orElseGet(() -> newWeeklyComparison(adviser, key.isoYear(), key.weekNumber()));

            wsc.setMonth(weekRows.get(0).saleDate().getMonthValue());
            wsc.setCurrentWeekSales(currentSales);
            wsc.setPreviousWeekSales(previousSales);
            wsc.setGrowthPercentage(Growth.percent(previousSales, currentSales));
            weeklyComparisonRepository.save(wsc);
        }
    }

    private WeeklySalesComparison newWeeklyComparison(Adviser adviser, int year, int weekNumber) {
        WeeklySalesComparison wsc = new WeeklySalesComparison();
        wsc.setAdviser(adviser);
        wsc.setYear(year);
        wsc.setWeekNumber(weekNumber);
        return wsc;
    }

    // ─── Matching de asesores ─────────────────────────────────────────────────

    /** Primero entre los activos que venden; si no hay match, entre el resto (inactivos y roles que no venden). */
    private Map<String, Optional<Adviser>> matchVendors(Long storeId, List<CsvRow> rows) {
        // Solo asesores de esta tienda y no borrados (§5): un DELETED no participa del match
        Map<Boolean, List<Adviser>> bySelling = adviserRepository.findVisibleByStore(storeId).stream()
                .collect(Collectors.partitioningBy(a ->
                        a.getStatus() == AdviserStatus.ACTIVE && !TeamRole.NON_SELLING.contains(a.getTeamRole())));
        Map<String, Adviser> selling = lookupByName(bySelling.get(true));
        Map<String, Adviser> others = lookupByName(bySelling.get(false));

        return rows.stream().map(CsvRow::vendor).distinct().collect(Collectors.toMap(
                vendor -> vendor,
                vendor -> resolveAdviser(vendor, selling).or(() -> resolveAdviser(vendor, others))));
    }

    private Map<String, Adviser> lookupByName(List<Adviser> advisers) {
        return advisers.stream()
                .collect(Collectors.toMap(
                        adviser -> Names.normalize(adviser.getName() + " " + adviser.getLastname()),
                        adviser -> adviser,
                        (a, b) -> a
                ));
    }

    private Map<GroupKey, List<CsvRow>> groupByVendorAndPeriod(List<CsvRow> rows) {
        return rows.stream().collect(Collectors.groupingBy(row ->
                new GroupKey(row.vendor(), row.saleDate().getYear(), row.saleDate().getMonthValue())
        ));
    }

    private Optional<Adviser> resolveAdviser(String vendorName, Map<String, Adviser> advisersByNormalizedName) {
        String normalizedVendor = Names.normalize(vendorName);
        Adviser exact = advisersByNormalizedName.get(normalizedVendor);
        if (exact != null) return Optional.of(exact);

        Set<String> vendorWords = Set.of(normalizedVendor.split("\\s+"));
        return advisersByNormalizedName.entrySet().stream()
                .filter(e -> vendorWords.containsAll(Set.of(e.getKey().split("\\s+"))))
                .map(Map.Entry::getValue)
                .findFirst();
    }

    // ─── Mapping a respuesta ──────────────────────────────────────────────────

    private AdviserSalesReportResponse toResponse(AdviserSalesReport report) {
        Optional<WeeklySalesComparison> latestWow = weeklyComparisonRepository
                .findTopByAdviserIdAndYearAndMonthOrderByWeekNumberDesc(
                        report.getAdviser().getId(), report.getYear(), report.getMonth());

        int invoiceCount  = report.getInvoiceCount();
        int unitsSold     = report.getUnitsSold();
        double grossSales = report.getGrossSales() != null ? report.getGrossSales() : 0.0;

        return AdviserSalesReportResponse.builder()
                .adviserId(report.getAdviser().getId())
                .adviserName(report.getAdviser().getName() + " " + report.getAdviser().getLastname())
                .year(report.getYear())
                .month(report.getMonth())
                .invoiceCount(invoiceCount)
                .unitsSold(unitsSold)
                .upt(report.getUpt())
                .grossSales(grossSales)
                .netSales(report.getNetSales())
                .atv(invoiceCount > 0 ? grossSales / invoiceCount : null)
                .aup(unitsSold > 0 ? grossSales / unitsSold : null)
                .starProductSku(report.getStarProductSku())
                .starProductQty(report.getStarProductQty())
                .wowCurrentWeekSales(latestWow.map(WeeklySalesComparison::getCurrentWeekSales).orElse(null))
                .wowPreviousWeekSales(latestWow.map(WeeklySalesComparison::getPreviousWeekSales).orElse(null))
                .wowGrowthPercentage(latestWow.map(WeeklySalesComparison::getGrowthPercentage).orElse(null))
                .build();
    }

    private SalesReportSummaryResponse computeSummary(List<AdviserSalesReportResponse> advisers, WeeklyTopProduct topProduct) {
        if (advisers.isEmpty()) {
            return new SalesReportSummaryResponse(0, 0, 0.0, 0.0, 0.0, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
        }

        int totalInvoices  = advisers.stream().mapToInt(AdviserSalesReportResponse::getInvoiceCount).sum();
        int totalUnits     = advisers.stream().mapToInt(AdviserSalesReportResponse::getUnitsSold).sum();
        double totalGross  = advisers.stream().mapToDouble(a -> a.getGrossSales() != null ? a.getGrossSales() : 0.0).sum();
        double generalUpt  = totalInvoices > 0 ? (double) totalUnits / totalInvoices : 0.0;
        double storeAtv    = totalInvoices > 0 ? totalGross / totalInvoices : 0.0;

        double storeWowCurrent  = advisers.stream().mapToDouble(a -> a.getWowCurrentWeekSales()  != null ? a.getWowCurrentWeekSales()  : 0.0).sum();
        double storeWowPrevious = advisers.stream().mapToDouble(a -> a.getWowPreviousWeekSales() != null ? a.getWowPreviousWeekSales() : 0.0).sum();
        // Sin semana anterior no hay crecimiento que calcular (if/else: un ternario con null y double desempaqueta el null)
        Double storeWowGrowth = null;
        if (storeWowPrevious != 0.0) storeWowGrowth = ((storeWowCurrent - storeWowPrevious) / storeWowPrevious) * 100.0;
        else if (storeWowCurrent > 0.0) storeWowGrowth = 100.0;

        AdviserSalesReportResponse bestUpt = advisers.stream()
                .max(Comparator.comparingDouble(a -> a.getUpt() != null ? a.getUpt() : 0.0))
                .orElse(null);

        AdviserSalesReportResponse bestAup = advisers.stream()
                .filter(a -> a.getAup() != null)
                .max(Comparator.comparingDouble(AdviserSalesReportResponse::getAup))
                .orElse(null);

        AdviserSalesReportResponse bestAtv = advisers.stream()
                .filter(a -> a.getAtv() != null)
                .max(Comparator.comparingDouble(AdviserSalesReportResponse::getAtv))
                .orElse(null);

        return new SalesReportSummaryResponse(
                totalInvoices, totalUnits, totalGross, generalUpt, storeAtv,
                storeWowCurrent, storeWowPrevious, storeWowGrowth,
                bestUpt != null ? bestUpt.getAdviserId() : null,
                bestUpt != null ? bestUpt.getAdviserName() : null,
                bestUpt != null ? bestUpt.getUpt() : null,
                bestAup != null ? bestAup.getAdviserId() : null,
                bestAup != null ? bestAup.getAdviserName() : null,
                bestAup != null ? bestAup.getAup() : null,
                bestAtv != null ? bestAtv.getAdviserId() : null,
                bestAtv != null ? bestAtv.getAdviserName() : null,
                bestAtv != null ? bestAtv.getAtv() : null,
                topProduct != null ? topProduct.getSku() : null,
                topProduct != null ? topProduct.getQty() : null
        );
    }

    // ─── Producto estrella por asesor ─────────────────────────────────────────

    private record StarProduct(String sku, int qty) {}

    private StarProduct starProductFrom(List<CsvRow> rows) {
        return rows.stream()
                .collect(Collectors.groupingBy(CsvRow::sku,
                        Collectors.teeing(
                                Collectors.summingDouble(CsvRow::netAmount),
                                Collectors.summingInt(CsvRow::qty),
                                (net, qty) -> net * Math.log1p(qty))))
                .entrySet().stream()
                .filter(e -> unitsOf(rows, e.getKey()) > 0) // un SKU con unidades netas <= 0 no puede ser estrella
                .max(Map.Entry.comparingByValue())
                .map(best -> {
                    int qty = rows.stream()
                            .filter(r -> r.sku().equals(best.getKey()))
                            .mapToInt(CsvRow::qty)
                            .sum();
                    return new StarProduct(best.getKey(), qty);
                })
                .orElse(null);
    }

    private int unitsOf(List<CsvRow> rows, String sku) {
        return rows.stream().filter(r -> r.sku().equals(sku)).mapToInt(CsvRow::qty).sum();
    }

    // ─── Utilidades ──────────────────────────────────────────────────────────

    /** El CODIGO_DE_SUCURSAL de cada fila debe ser el de la tienda actual (§10.2); si no, 400 sin escribir. */
    private void requireSameStore(Long storeId, List<CsvRow> rows) {
        String code = storeRepository.findById(storeId).orElseThrow().getCode();
        Set<String> foreign = rows.stream().map(CsvRow::storeCode)
                .filter(c -> !code.equals(c)).collect(Collectors.toCollection(TreeSet::new));
        if (!foreign.isEmpty()) {
            throw new BusinessException("El archivo trae ventas de otra sucursal (código " + String.join(", ", foreign)
                    + "); esta tienda es la " + code + ". No se cargó nada.");
        }
    }

    private List<CsvRow> parseFile(MultipartFile file) {
        try {
            return csvParser.parse(file.getInputStream());
        } catch (Exception e) {
            throw new IllegalArgumentException("No se pudo leer el archivo CSV: " + e.getMessage(), e);
        }
    }

    private record GroupKey(String vendorName, int year, int month) {}
    private record MonthlyResult(int processedCount, List<String> unmatchedVendors, List<String> inactiveAdvisers) {}
    private record WeekKey(int isoYear, int weekNumber) {}
}
