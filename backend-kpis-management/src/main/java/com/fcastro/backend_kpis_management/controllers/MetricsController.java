package com.fcastro.backend_kpis_management.controllers;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fcastro.backend_kpis_management.model.dto.metrics.DailyPulseDay;
import com.fcastro.backend_kpis_management.model.dto.metrics.DashboardMetricsResponse;
import com.fcastro.backend_kpis_management.security.CurrentStore;
import com.fcastro.backend_kpis_management.services.MetricsService;

import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;


@RestController
@RequestMapping("/api/metrics")
@RequiredArgsConstructor
public class MetricsController {

    private final MetricsService metricsService;

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardMetricsResponse> getDashboardMetrics(
            @CurrentStore Long storeId,
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate cutoffDate) {
        return ResponseEntity.ok(metricsService.getDashboardMetrics(storeId, year, month, cutoffDate));
    }

    @GetMapping("/daily-pulse")
    public List<DailyPulseDay> getDailyPulse(@CurrentStore Long storeId, @RequestParam int year, @RequestParam int month) {
        return metricsService.getDailyPulse(storeId, year, month);
    }
}
