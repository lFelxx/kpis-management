package com.fcastro.backend_kpis_management.controllers;

import com.fcastro.backend_kpis_management.model.dto.prediction.*;
import com.fcastro.backend_kpis_management.services.PredictionService;
import com.fcastro.backend_kpis_management.security.CurrentStore;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/predictions")
@RequiredArgsConstructor
public class PredictionController {

    private final PredictionService predictionService;

    @GetMapping("/closing/{adviserId}")
    public ResponseEntity<ClosingPredictionResponse> predictClosing(
            @CurrentStore Long storeId,
            @PathVariable Long adviserId,
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(predictionService.predictClosingForAdviser(storeId, adviserId, year, month));
    }

    @GetMapping("/risk/{adviserId}")
    public ResponseEntity<RiskDetectionResponse> detectRisk(
            @CurrentStore Long storeId,
            @PathVariable Long adviserId,
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(predictionService.detectRiskForAdviser(storeId, adviserId, year, month));
    }

    @GetMapping("/store-closing")
    public ResponseEntity<StoreClosingResponse> predictStoreClosing(
            @CurrentStore Long storeId,
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(predictionService.predictStoreClosing(storeId, year, month));
    }

    @GetMapping("/patterns/{adviserId}")
    public ResponseEntity<PatternResponse> analyzePatterns(
            @CurrentStore Long storeId,
            @PathVariable Long adviserId) {
        return ResponseEntity.ok(predictionService.analyzePatternsForAdviser(storeId, adviserId));
    }

    @GetMapping("/anomalies/{adviserId}")
    public ResponseEntity<AnomalyResponse> detectAnomalies(
            @CurrentStore Long storeId,
            @PathVariable Long adviserId,
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(predictionService.detectAnomaliesForAdviser(storeId, adviserId, year, month));
    }

    @GetMapping("/insights/{adviserId}")
    public ResponseEntity<AdviserInsightResponse> getAdviserInsight(
            @CurrentStore Long storeId,
            @PathVariable Long adviserId,
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(predictionService.getAdviserInsight(storeId, adviserId, year, month));
    }
}
