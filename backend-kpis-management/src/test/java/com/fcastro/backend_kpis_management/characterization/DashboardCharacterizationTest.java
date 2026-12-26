package com.fcastro.backend_kpis_management.characterization;

import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.repositories.AdviserRepository;
import com.fcastro.backend_kpis_management.repositories.MonthlySummaryRepository;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;
import com.fcastro.backend_kpis_management.services.BudgetTemplateService;
import com.fcastro.backend_kpis_management.services.MetricsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;

class DashboardCharacterizationTest extends CharacterizationTestBase {

    @Autowired MetricsService metricsService;
    @Autowired BudgetTemplateService budgetTemplateService;
    @Autowired AdviserRepository adviserRepository;
    @Autowired MonthlySummaryRepository monthlySummaryRepository;
    @Autowired StoreRepository storeRepository;

    @Test
    void dashboard_nov_2026_con_tres_fechas_de_corte() throws Exception {
        Map<String, Object> out = new TreeMap<>();
        for (int day : new int[]{10, 20, 30}) {
            out.put("cutoff_2026-11-" + day, metricsService.getDashboardMetrics(1L, 2026, 11, LocalDate.of(2026, 11, day)));
        }
        Snapshot.assertMatches("dashboard_2026_11", out);
    }

    /** §9.1 (B2): el total incluye al auxiliar 6 (32.426.823); el promedio solo suma y divide entre los 7 activos que venden. */
    @Test
    void promedio_soloConsideraActivosQueVenden() {
        var d = metricsService.getDashboardMetrics(1L, 2026, 11, LocalDate.of(2026, 11, 20));
        assertThat(d.totalSales()).isEqualTo(466_503_661.0);
        assertThat(d.activeAdvisers()).isEqualTo(7);
        assertThat(d.averageSales()).isEqualTo(434_076_838.0 / 7);
    }

    /**
     * Ajustar el presupuesto crea un MonthlySummary (0 ventas) por asesor activo que vende. Usa la plantilla
     * de noviembre del fixture: un asesor nuevo sin ventas debe tener su fila y salir como peor asesor.
     */
    @Test
    void asesorSinVentas_trasAjustarPresupuesto_esElPeor() {
        Adviser nuevo = new Adviser();
        nuevo.setName("NUEVO");
        nuevo.setLastname("SINVENTAS");
        nuevo.setStore(storeRepository.findFirstByOrderByIdAsc().orElseThrow());
        nuevo = adviserRepository.save(nuevo);

        LocalDate day = LocalDate.of(2026, 11, 5);
        int count = budgetTemplateService.getByYearAndMonth(1L, 2026, 11).days().stream()
                .filter(d -> d.date().equals(day)).findFirst().orElseThrow().adviserCount();
        budgetTemplateService.updateAdviserCount(1L, 2026, 11, day, count); // mismo conteo: solo dispara la sincronización

        assertThat(monthlySummaryRepository.findByAdviserIdAndYearAndMonth(nuevo.getId(), 2026, 11)).isPresent();
        var worst = metricsService.getDashboardMetrics(1L, 2026, 11, LocalDate.of(2026, 11, 30)).worstAdviser();
        assertThat(worst).isNotNull();
        assertThat(worst.adviserId()).isEqualTo(nuevo.getId());
        assertThat(worst.totalSales()).isZero();
    }
}
