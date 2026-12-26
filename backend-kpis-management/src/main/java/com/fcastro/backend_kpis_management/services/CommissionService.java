package com.fcastro.backend_kpis_management.services;

import java.time.LocalDate;
import java.util.List;

import com.fcastro.backend_kpis_management.model.entities.Adviser;

/**
 * Comisión del asesor según ventas del mes y cumplimiento global de la tienda (mismo mes).
 */
public interface CommissionService {

    /**
     * % cumplimiento de la tienda: ventas totales / meta acumulada hasta cutoffDate (mismo año/mes).
     */
    double computeStoreGoalAchievementPercent(Long storeId, int year, int month, LocalDate cutoffDate);

    /**
     * Tasa efectiva aplicada sobre las ventas del asesor (porcentaje, ej. 1,2 para 1,2%).
     * Misma regla que la comisión: bajo el umbral de la tienda (propio o global) → 0; sobre él, proporcional; ≥100% → porcentaje base de app_config.
     */
    double computeEffectiveCommissionRatePercent(Long storeId, double storeAchievementPercent);

    /**
     * Comisión en dinero para un monto de ventas del asesor y el % de cumplimiento de la tienda.
     * Mismas reglas de umbral y porcentaje base que la tasa efectiva.
     */
    double computeCommission(Long storeId, double adviserSales, double storeAchievementPercent);

    /**
     * Comisión por cada mes del año (índice 0 = enero) para el asesor indicado.
     */
    List<Double> computeMonthlyCommissionsForAdviser(Long storeId, Adviser adviser, int year);
}
