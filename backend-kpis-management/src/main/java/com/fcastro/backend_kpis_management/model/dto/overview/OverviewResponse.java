package com.fcastro.backend_kpis_management.model.dto.overview;

import java.time.LocalDate;
import java.util.List;

/** Dashboard central (spec §7.2): empresa, zonas, ranking de tiendas y tiendas en riesgo. */
public record OverviewResponse(
        int year,
        int month,
        LocalDate cutoffDate,
        Totals company,
        List<ZoneOverview> zones,
        List<StoreOverview> storeRanking,
        List<StoreOverview> atRiskStores
) {

    /**
     * Cifras de una tienda, zona o empresa. La proyección es la suma de las de las tiendas; si alguna tienda
     * no tiene proyección (ML caído), projectedSales, monthGoal, projectedAchievementPct y confidence van en null.
     */
    public record Totals(
            double sales,
            double goalToDate,
            double achievementPct,
            Double projectedSales,
            Double monthGoal,
            Double projectedAchievementPct,
            String confidence,
            int storesWithoutProjection
    ) {}

    public record StoreOverview(
            Long storeId,
            String storeName,
            Long zoneId,
            String zoneName,
            Totals totals,
            String riskLevel,
            double commissionThresholdPct
    ) {}

    public record ZoneOverview(
            Long zoneId,
            String zoneName,
            Totals totals,
            StoreRef bestStore,
            AdviserRef bestAdviser,
            TopProduct topProduct
    ) {}

    public record StoreRef(Long storeId, String storeName, double achievementPct) {}

    public record AdviserRef(Long adviserId, String adviserName, Long storeId, String storeName,
                             double totalSales, double goalAchievement) {}

    public record TopProduct(String sku, int qty) {}
}
