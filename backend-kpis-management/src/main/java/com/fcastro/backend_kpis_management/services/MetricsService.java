package com.fcastro.backend_kpis_management.services;

import com.fcastro.backend_kpis_management.model.dto.metrics.DashboardMetricsResponse;

import com.fcastro.backend_kpis_management.model.dto.metrics.DailyPulseDay;

import java.time.LocalDate;
import java.util.List;

public interface MetricsService {

    DashboardMetricsResponse getDashboardMetrics(Long storeId, int year, int month, LocalDate cutoffDate);

    /** Un registro por día del mes: venta de la tienda y presupuesto del día. */
    List<DailyPulseDay> getDailyPulse(Long storeId, int year, int month);

}
