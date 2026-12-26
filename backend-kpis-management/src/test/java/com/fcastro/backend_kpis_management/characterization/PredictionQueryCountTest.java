package com.fcastro.backend_kpis_management.characterization;

import com.fcastro.backend_kpis_management.client.MlServiceClient;
import com.fcastro.backend_kpis_management.services.PredictionService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;

@TestPropertySource(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
class PredictionQueryCountTest extends CharacterizationTestBase {

    @Autowired PredictionService predictionService;
    @Autowired EntityManagerFactory emf;
    @MockitoBean MlServiceClient mlServiceClient;

    @Test
    void predictStoreClosing_hace_como_maximo_10_queries() {
        var stats = emf.unwrap(SessionFactory.class).getStatistics();
        stats.clear();

        predictionService.predictStoreClosing(1L, 2026, 11);

        assertThat(stats.getPrepareStatementCount()).as("queries").isLessThanOrEqualTo(10);
    }
}
