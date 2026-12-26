package com.fcastro.backend_kpis_management.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fcastro.backend_kpis_management.fixtures.BudgetWorkbook;
import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.model.entities.AppConfig;
import com.fcastro.backend_kpis_management.model.entities.Goal;
import com.fcastro.backend_kpis_management.model.entities.MonthlySummary;
import com.fcastro.backend_kpis_management.model.entities.Sale;
import com.fcastro.backend_kpis_management.model.entities.Store;
import com.fcastro.backend_kpis_management.model.entities.User;
import com.fcastro.backend_kpis_management.model.enums.EntityStatus;
import com.fcastro.backend_kpis_management.model.enums.Role;
import com.fcastro.backend_kpis_management.repositories.AdviserRepository;
import com.fcastro.backend_kpis_management.repositories.AppConfigRepository;
import com.fcastro.backend_kpis_management.repositories.GoalRepository;
import com.fcastro.backend_kpis_management.repositories.MonthlySummaryRepository;
import com.fcastro.backend_kpis_management.repositories.SaleRepository;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;
import com.fcastro.backend_kpis_management.repositories.UserRepository;
import com.fcastro.backend_kpis_management.services.AppConfigService;
import com.fcastro.backend_kpis_management.services.BudgetTemplateService;
import com.fcastro.backend_kpis_management.services.CommissionService;
import com.fcastro.backend_kpis_management.services.GoalResolver;

/** T16: dashboard, comisión y umbral por tienda. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Sql("/fixtures/tienda.sql")
class MetricsStoreScopeTest {

    private static final String PASSWORD = "clave123";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired StoreRepository stores;
    @Autowired UserRepository users;
    @Autowired AdviserRepository advisers;
    @Autowired GoalRepository goals;
    @Autowired MonthlySummaryRepository summaries;
    @Autowired SaleRepository saleRows;
    @Autowired AppConfigRepository appConfig;
    @Autowired AppConfigService appConfigService;
    @Autowired CommissionService commissionService;
    @Autowired GoalResolver goalResolver;
    @Autowired BudgetTemplateService budgetTemplateService;
    @Autowired PasswordEncoder encoder;

    Long storeA, storeB;
    Long anaA, beaB;
    String token;

    @BeforeEach
    void data() throws Exception {
        storeA = 1L;
        Store b = new Store();
        b.setCode("B1");
        b.setName("Tienda B");
        b.setZone(stores.findById(storeA).orElseThrow().getZone());
        b.setStatus(EntityStatus.ACTIVE);
        storeB = stores.save(b).getId();
        anaA = adviser("Ana", "Uno", storeA);
        beaB = adviser("Bea", "Dos", storeB);
        goal(anaA, 1000.0);
        sales(anaA, 500.0);
        sales(beaB, 700.0);

        User u = new User();
        u.setUsername("admin16");
        u.setEmail("admin16@test.com");
        u.setPassword(encoder.encode(PASSWORD));
        u.setActive(true);
        u.setRole(Role.COMPANY_ADMIN);
        users.saveAndFlush(u);
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin16\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        token = json.readTree(body).get("jwt").asText();
    }

    @Test
    void dashboard_esPorTienda_yUsaLaPlantillaDeEsaTienda() throws Exception {
        MockMultipartFile xlsx = BudgetWorkbook.upload(2026, 5);
        mvc.perform(as(multipart("/api/v1/budget-template/upload").file(xlsx).param("year", "2026").param("month", "5"), storeB))
                .andExpect(status().isOk());

        JsonNode a = dashboard(storeA);
        assertThat(a.get("activeAdvisers").asInt()).isEqualTo(1);
        assertThat(a.get("totalSales").asDouble()).isEqualTo(500.0);
        assertThat(a.get("totalGoal").asDouble()).isEqualTo(1000.0); // meta manual de A; no ve la plantilla de B
        assertThat(a.get("bestAdviser").get("adviserName").asText()).isEqualTo("Ana");

        JsonNode b = dashboard(storeB);
        assertThat(b.get("activeAdvisers").asInt()).isEqualTo(1);
        assertThat(b.get("totalSales").asDouble()).isEqualTo(700.0);
        assertThat(b.get("totalGoal").asDouble())
                .isEqualTo(budgetTemplateService.calculatePafUpToDate(storeB, 2026, 5, LocalDate.of(2026, 5, 31)))
                .isNotEqualTo(1000.0);
        assertThat(b.get("bestAdviser").get("adviserName").asText()).isEqualTo("Bea");
    }

    @Test
    void pulsoDiario_sumaLaVentaDeCadaTienda_yTraeSuPresupuesto() throws Exception {
        MockMultipartFile xlsx = BudgetWorkbook.upload(2026, 5);
        mvc.perform(as(multipart("/api/v1/budget-template/upload").file(xlsx).param("year", "2026").param("month", "5"), storeB))
                .andExpect(status().isOk());
        sale(beaB, LocalDate.of(2026, 5, 4), 300.0);
        sale(beaB, LocalDate.of(2026, 5, 4), 50.0);
        sale(anaA, LocalDate.of(2026, 5, 4), 999.0);

        JsonNode b = pulse(storeB);
        assertThat(b.size()).isEqualTo(31);
        assertThat(b.get(3).get("date").asText()).isEqualTo("2026-05-04");
        assertThat(b.get(3).get("sales").asDouble()).isEqualTo(350.0);
        double budgetB = 0;
        for (JsonNode d : b) budgetB += d.get("budget").asDouble();
        assertThat(budgetB).isPositive();

        JsonNode a = pulse(storeA);
        assertThat(a.get(3).get("sales").asDouble()).isEqualTo(999.0);
        for (JsonNode d : a) assertThat(d.get("budget").asDouble()).isZero(); // A no tiene plantilla
    }

    @Test
    void metaDeTiendaConPlantillaYSinAsesores_esElPaf() throws Exception {
        MockMultipartFile xlsx = BudgetWorkbook.upload(2026, 5);
        mvc.perform(as(multipart("/api/v1/budget-template/upload").file(xlsx).param("year", "2026").param("month", "5"), storeB))
                .andExpect(status().isOk());
        LocalDate cutoff = LocalDate.of(2026, 5, 31);
        assertThat(goalResolver.storeUpToDate(storeB, java.util.List.of(), 2026, 5, cutoff))
                .isEqualTo(budgetTemplateService.calculatePafUpToDate(storeB, 2026, 5, cutoff));
    }

    @Test
    void umbralPropioDeLaTienda_sobrescribeElGlobal() {
        assertThat(appConfigService.commissionThresholdPct(storeA)).isEqualTo(80.0);
        Store s = stores.findById(storeA).orElseThrow();
        s.setCommissionThresholdPct(90.0);
        stores.saveAndFlush(s);
        assertThat(appConfigService.commissionThresholdPct(storeA)).isEqualTo(90.0);
        assertThat(appConfigService.commissionThresholdPct(storeB)).isEqualTo(80.0);
        assertThat(commissionService.computeEffectiveCommissionRatePercent(storeA, 85.0)).isEqualTo(0.0);
        assertThat(commissionService.computeEffectiveCommissionRatePercent(storeB, 85.0)).isEqualTo(1.02);
    }

    @Test
    void sinUmbralPropio_usaAppConfig_yElPorcentajeBaseSaleDeAhi() {
        appConfig.saveAndFlush(new AppConfig("commission.threshold_pct", "70"));
        assertThat(appConfigService.commissionThresholdPct(storeA)).isEqualTo(70.0);
        assertThat(commissionService.computeEffectiveCommissionRatePercent(storeA, 75.0)).isEqualTo(0.9);

        assertThat(appConfigService.commissionBasePct().doubleValue()).isEqualTo(1.2);
        appConfig.saveAndFlush(new AppConfig("commission.base_pct", "2"));
        assertThat(commissionService.computeEffectiveCommissionRatePercent(storeA, 100.0)).isEqualTo(2.0);
    }

    @Test
    void sinFilaEnAppConfig_fallaConClaridad() {
        appConfig.deleteById("commission.threshold_pct");
        appConfig.flush();
        assertThatThrownBy(() -> appConfigService.commissionThresholdPct(storeA))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("commission.threshold_pct");
    }

    // ─── helpers ─────────────────────────────────────────────────────────────

    private JsonNode dashboard(Long storeId) throws Exception {
        return json.readTree(mvc.perform(as(get("/api/metrics/dashboard?year=2026&month=5&cutoffDate=2026-05-31"), storeId))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private JsonNode pulse(Long storeId) throws Exception {
        return json.readTree(mvc.perform(as(get("/api/metrics/daily-pulse?year=2026&month=5"), storeId))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private void sale(Long adviserId, LocalDate date, double amount) {
        Sale s = new Sale();
        s.setAdviser(advisers.getReferenceById(adviserId));
        s.setSaleDate(date);
        s.setAmount(amount);
        saleRows.saveAndFlush(s);
    }

    private Long adviser(String name, String lastname, Long storeId) {
        Adviser a = new Adviser();
        a.setName(name);
        a.setLastname(lastname);
        a.setStore(stores.findById(storeId).orElseThrow());
        return advisers.saveAndFlush(a).getId();
    }

    private void goal(Long adviserId, double value) {
        Goal g = new Goal();
        g.setAdviser(advisers.getReferenceById(adviserId));
        g.setYear(2026);
        g.setMonth(5);
        g.setGoalValue(value);
        goals.saveAndFlush(g);
    }

    private void sales(Long adviserId, double total) {
        MonthlySummary s = new MonthlySummary();
        s.setAdviser(advisers.getReferenceById(adviserId));
        s.setYear(2026);
        s.setMonth(5);
        s.setTotalSales(total);
        summaries.saveAndFlush(s);
    }

    private MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder b, Long storeId) {
        return b.header("Authorization", "Bearer " + token).header("X-Store-Id", storeId);
    }
}
