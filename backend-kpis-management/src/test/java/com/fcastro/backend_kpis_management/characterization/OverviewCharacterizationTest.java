package com.fcastro.backend_kpis_management.characterization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.fcastro.backend_kpis_management.client.MlServiceClient;
import com.fcastro.backend_kpis_management.model.dto.prediction.StoreClosingRequest;
import com.fcastro.backend_kpis_management.model.dto.prediction.StoreClosingResponse;
import com.fcastro.backend_kpis_management.model.entities.User;
import com.fcastro.backend_kpis_management.model.enums.Role;
import com.fcastro.backend_kpis_management.repositories.UserRepository;
import com.fcastro.backend_kpis_management.services.MetricsService;
import com.fcastro.backend_kpis_management.services.OverviewService;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;

/** T24: con La Estación sola, la cifra de empresa del dashboard central es la del dashboard de tienda (snapshot dashboard_2026_11). */
class OverviewCharacterizationTest extends CharacterizationTestBase {

    @Autowired OverviewService overviewService;
    @Autowired MetricsService metricsService;
    @Autowired UserRepository users;
    @MockitoBean MlServiceClient ml;

    @Test
    void laEstacionSola_empresaIgualAlDashboard() throws Exception {
        when(ml.predictStoreClosings(any())).thenAnswer(inv -> {
            Map<Long, StoreClosingRequest> reqs = inv.getArgument(0);
            Map<Long, StoreClosingResponse> out = new HashMap<>();
            reqs.forEach((id, r) -> out.put(id, new StoreClosingResponse(r.storeGoal() * 1.05, 0, r.storeGoal(), 105.0,
                    "high", "low", 0, 0, List.of())));
            return out;
        });
        User u = new User();
        u.setUsername("nacional");
        u.setEmail("nacional@test.com");
        u.setPassword("x");
        u.setActive(true);
        u.setRole(Role.NATIONAL_MANAGER);
        UserDetailsImpl national = UserDetailsImpl.build(users.saveAndFlush(u));

        Map<String, Object> out = new java.util.TreeMap<>();
        for (int day : new int[]{10, 20, 30}) {
            LocalDate cutoff = LocalDate.of(2026, 11, day);
            var overview = overviewService.overview(national, 2026, 11, cutoff, null, null);
            var dashboard = metricsService.getDashboardMetrics(1L, 2026, 11, cutoff);
            assertThat(overview.company().sales()).isEqualTo(dashboard.totalSales());
            assertThat(overview.company().goalToDate()).isEqualTo(dashboard.totalGoal());
            assertThat(overview.company().achievementPct()).isEqualTo(dashboard.goalAchievement());
            out.put("cutoff_2026-11-" + day, overview);
        }
        Snapshot.assertMatches("overview_2026_11", out);
    }
}
