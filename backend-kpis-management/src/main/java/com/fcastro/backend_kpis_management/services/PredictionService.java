package com.fcastro.backend_kpis_management.services;

import com.fcastro.backend_kpis_management.model.dto.prediction.*;

import java.util.Collection;
import java.util.Map;

public interface PredictionService {
    ClosingPredictionResponse predictClosingForAdviser(Long storeId, Long adviserId, int year, int month);
    RiskDetectionResponse detectRiskForAdviser(Long storeId, Long adviserId, int year, int month);
    StoreClosingResponse predictStoreClosing(Long storeId, int year, int month);
    /** Cierre de varias tiendas: datos leídos en el hilo del llamador, ML en paralelo; falta la tienda cuyo ML falló. */
    Map<Long, StoreClosingResponse> predictStoreClosings(Collection<Long> storeIds, int year, int month);
    PatternResponse analyzePatternsForAdviser(Long storeId, Long adviserId);
    AnomalyResponse detectAnomaliesForAdviser(Long storeId, Long adviserId, int year, int month);
    AdviserInsightResponse getAdviserInsight(Long storeId, Long adviserId, int year, int month);
}
