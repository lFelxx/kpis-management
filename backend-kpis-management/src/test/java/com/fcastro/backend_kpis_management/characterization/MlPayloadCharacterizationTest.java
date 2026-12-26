package com.fcastro.backend_kpis_management.characterization;

import com.fcastro.backend_kpis_management.client.MlServiceClient;
import com.fcastro.backend_kpis_management.model.dto.prediction.ClosingPredictionRequest;
import com.fcastro.backend_kpis_management.model.dto.prediction.RiskDetectionRequest;
import com.fcastro.backend_kpis_management.model.dto.prediction.StoreClosingRequest;
import com.fcastro.backend_kpis_management.services.PredictionService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

/** El cliente ML devuelve null (mock): solo interesa el request que Java construye. Hoy fijo = 2026-11-20. */
class MlPayloadCharacterizationTest extends CharacterizationTestBase {

    @Autowired PredictionService predictionService;
    @MockitoBean MlServiceClient mlServiceClient;

    @Test
    void request_closing_asesor_sin_exclusion() throws Exception {
        predictionService.predictClosingForAdviser(1L, 1L, 2026, 11);
        var captor = ArgumentCaptor.forClass(ClosingPredictionRequest.class);
        verify(mlServiceClient).predictClosing(captor.capture());
        Snapshot.assertMatches("ml_closing_request_adviser1_2026_11", captor.getValue());
    }

    @Test
    void request_risk_asesor_con_exclusion() throws Exception {
        predictionService.detectRiskForAdviser(1L, 13L, 2026, 11);
        var captor = ArgumentCaptor.forClass(RiskDetectionRequest.class);
        verify(mlServiceClient).detectRisk(captor.capture());
        Snapshot.assertMatches("ml_risk_request_adviser13_2026_11", captor.getValue());
    }

    @Test
    void request_closing_mesFuturo_noTieneDiasTranscurridos_niVentas() throws Exception {
        predictionService.predictClosingForAdviser(1L, 1L, 2027, 2);
        var captor = ArgumentCaptor.forClass(ClosingPredictionRequest.class);
        verify(mlServiceClient).predictClosing(captor.capture());
        assertThat(captor.getValue().currentDay()).isZero();
        assertThat(captor.getValue().daysInMonth()).isEqualTo(28);
        assertThat(captor.getValue().currentSales()).isZero();
    }

    @Test
    void request_store_closing() throws Exception {
        predictionService.predictStoreClosing(1L, 2026, 11);
        var captor = ArgumentCaptor.forClass(StoreClosingRequest.class);
        verify(mlServiceClient).predictStoreClosing(captor.capture());
        Snapshot.assertMatches("ml_store_closing_request_2026_11", captor.getValue());
    }
}
