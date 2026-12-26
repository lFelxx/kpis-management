package com.fcastro.backend_kpis_management.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fcastro.backend_kpis_management.characterization.TestClockConfig;
import com.fcastro.backend_kpis_management.client.MlServiceClient;
import com.fcastro.backend_kpis_management.model.dto.prediction.StoreClosingRequest;
import com.fcastro.backend_kpis_management.model.dto.prediction.StoreClosingResponse;
import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.model.entities.Goal;
import com.fcastro.backend_kpis_management.model.entities.MonthlySummary;
import com.fcastro.backend_kpis_management.model.entities.Store;
import com.fcastro.backend_kpis_management.model.entities.User;
import com.fcastro.backend_kpis_management.model.entities.WeeklyTopProduct;
import com.fcastro.backend_kpis_management.model.entities.Zone;
import com.fcastro.backend_kpis_management.model.enums.Role;
import com.fcastro.backend_kpis_management.repositories.AdviserRepository;
import com.fcastro.backend_kpis_management.repositories.GoalRepository;
import com.fcastro.backend_kpis_management.repositories.MonthlySummaryRepository;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;
import com.fcastro.backend_kpis_management.repositories.UserRepository;
import com.fcastro.backend_kpis_management.repositories.WeeklyTopProductRepository;
import com.fcastro.backend_kpis_management.repositories.ZoneRepository;

/**
 * T24: dashboard central con 2 tiendas en 2 zonas. La Estación (fixture, zona Central) y "Tienda Norte" (zona Norte),
 * sin plantilla de presupuesto: su meta sale de monthly_goal. El ML está mockeado: proyecta 110 % de la meta del mes
 * en La Estación (confianza high) y 50 % en Norte (confianza low).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Sql("/fixtures/la_estacion_2026_11.sql")
@Import(TestClockConfig.class)
class OverviewTest {

    private static final String PASSWORD = "clave123";
    private static final String QUERY = "?year=2026&month=11&cutoffDate=2026-11-20";
    private static final Long STORE_A = 1L;

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired PasswordEncoder encoder;
    @Autowired UserRepository users;
    @Autowired ZoneRepository zones;
    @Autowired StoreRepository stores;
    @Autowired AdviserRepository advisers;
    @Autowired MonthlySummaryRepository summaries;
    @Autowired GoalRepository goals;
    @Autowired WeeklyTopProductRepository topProducts;
    @MockitoBean MlServiceClient ml;

    Zone norte;
    Long storeB;
    final Set<Long> mlFails = new HashSet<>();

    @BeforeEach
    void data() {
        norte = new Zone();
        norte.setName("Norte");
        norte = zones.save(norte);
        Store b = new Store();
        b.setCode("N01");
        b.setName("Tienda Norte");
        b.setZone(norte);
        storeB = stores.save(b).getId();

        Adviser x = adviser("Xavi", b);
        Adviser y = adviser("Yoli", b);
        summary(x, 10_000_000);
        summary(y, 6_000_000);
        goal(x, 20_000_000);
        goal(y, 15_000_000);

        // semanas ISO de noviembre 2026: 44 (26-oct a 1-nov) a 49 (30-nov a 6-dic)
        top(b, 45, "AAA", 10);
        top(b, 49, "AAA", 15);
        top(b, 46, "BBB", 20);
        top(b, 40, "ZZZ", 100); // octubre: fuera del mes

        when(ml.predictStoreClosings(any())).thenAnswer(inv -> {
            Map<Long, StoreClosingRequest> reqs = inv.getArgument(0);
            Map<Long, StoreClosingResponse> out = new HashMap<>();
            reqs.forEach((id, r) -> {
                if (mlFails.contains(id)) return;
                boolean a = id.equals(STORE_A);
                double factor = a ? 1.1 : 0.5;
                out.put(id, new StoreClosingResponse(r.storeGoal() * factor, 0, r.storeGoal(), factor * 100,
                        a ? "high" : "low", a ? "low" : "high", 0, 0, List.of()));
            });
            return out;
        });
    }

    @Test
    void totalesDeZona_sonLaSumaDeSusTiendas_yEmpresaLaSumaDeZonas() throws Exception {
        JsonNode r = overview(national(), QUERY);

        JsonNode ranking = r.get("storeRanking");
        assertThat(ranking).hasSize(2);
        JsonNode est = store(ranking, STORE_A);
        JsonNode nor = store(ranking, storeB);
        assertThat(nor.at("/totals/sales").asDouble()).isEqualTo(16_000_000.0);
        assertThat(nor.at("/totals/goalToDate").asDouble()).isEqualTo(35_000_000.0);
        assertThat(nor.at("/totals/achievementPct").asDouble()).isEqualTo(45.71);
        assertThat(nor.at("/totals/projectedSales").asDouble()).isEqualTo(17_500_000.0);
        assertThat(nor.get("riskLevel").asText()).isEqualTo("high");
        // ranking por % de cumplimiento, de mayor a menor
        assertThat(ranking.get(0).get("storeId").asLong()).isEqualTo(STORE_A);

        JsonNode central = zone(r, "Central");
        JsonNode zn = zone(r, "Norte");
        for (String f : new String[]{"sales", "goalToDate", "projectedSales", "monthGoal"}) {
            assertThat(central.at("/totals/" + f).asDouble()).as(f).isEqualTo(est.at("/totals/" + f).asDouble());
            assertThat(zn.at("/totals/" + f).asDouble()).as(f).isEqualTo(nor.at("/totals/" + f).asDouble());
            assertThat(r.at("/company/" + f).asDouble()).as(f)
                    .isCloseTo(central.at("/totals/" + f).asDouble() + zn.at("/totals/" + f).asDouble(), within(1e-6));
        }
        double sales = r.at("/company/sales").asDouble();
        double goal = r.at("/company/goalToDate").asDouble();
        assertThat(r.at("/company/achievementPct").asDouble()).isCloseTo(sales / goal * 100, within(0.005));
        assertThat(r.at("/company/projectedAchievementPct").asDouble())
                .isCloseTo(r.at("/company/projectedSales").asDouble() / r.at("/company/monthGoal").asDouble() * 100, within(0.005));

        // confianza = la peor de las partes
        assertThat(central.at("/totals/confidence").asText()).isEqualTo("high");
        assertThat(zn.at("/totals/confidence").asText()).isEqualTo("low");
        assertThat(r.at("/company/confidence").asText()).isEqualTo("low");
        assertThat(r.at("/company/storesWithoutProjection").asInt()).isZero();

        // mejor tienda / mejor asesor / producto top de la zona
        assertThat(zn.at("/bestStore/storeId").asLong()).isEqualTo(storeB);
        assertThat(zn.at("/bestAdviser/adviserName").asText()).isEqualTo("Xavi");
        assertThat(zn.at("/bestAdviser/storeId").asLong()).isEqualTo(storeB);
        assertThat(zn.at("/topProduct/sku").asText()).isEqualTo("AAA");
        assertThat(zn.at("/topProduct/qty").asInt()).isEqualTo(25);
        // La Estación, semanas 44..49: 027154 02 (22) gana a 311730 01 (9 + 5)
        assertThat(central.at("/topProduct/sku").asText()).isEqualTo("027154 02");
        assertThat(central.at("/topProduct/qty").asInt()).isEqualTo(22);

        // tiendas en riesgo: proyección de cumplimiento (50 %) bajo el umbral de comisión (80 %)
        assertThat(r.get("atRiskStores")).hasSize(1);
        assertThat(r.at("/atRiskStores/0/storeId").asLong()).isEqualTo(storeB);
    }

    @Test
    void filtroPorZona_yPorTiendas() throws Exception {
        String token = national();
        JsonNode byZone = overview(token, QUERY + "&zoneId=" + norte.getId());
        assertThat(byZone.get("zones")).hasSize(1);
        assertThat(byZone.at("/company/sales").asDouble()).isEqualTo(16_000_000.0);

        JsonNode byStore = overview(token, QUERY + "&storeIds=" + STORE_A);
        assertThat(byStore.get("storeRanking")).hasSize(1);
        assertThat(byStore.at("/storeRanking/0/storeId").asLong()).isEqualTo(STORE_A);
    }

    @Test
    void coordinador_soloRecibeSuZona_yLoDemasSeDescartaSinError() throws Exception {
        String token = login(user(Role.ZONE_COORDINATOR, norte));
        JsonNode r = overview(token, QUERY);
        assertThat(r.get("zones")).hasSize(1);
        assertThat(r.at("/zones/0/zoneName").asText()).isEqualTo("Norte");
        assertThat(r.get("storeRanking")).hasSize(1);
        assertThat(r.at("/storeRanking/0/storeId").asLong()).isEqualTo(storeB);

        // pedir una tienda o zona fuera de su alcance no da 403: se descarta y el resultado queda vacío
        JsonNode other = overview(token, QUERY + "&storeIds=" + STORE_A);
        assertThat(other.get("storeRanking")).isEmpty();
        assertThat(other.at("/company/sales").asDouble()).isZero();
        JsonNode otherZone = overview(token, QUERY + "&zoneId=" + stores.findById(STORE_A).orElseThrow().getZone().getId());
        assertThat(otherZone.get("zones")).isEmpty();
    }

    @Test
    void siElMlFallaEnUnaTienda_elOverviewSigue_sinProyeccionParaEsaTienda() throws Exception {
        mlFails.add(storeB);
        JsonNode r = overview(national(), QUERY);

        JsonNode nor = store(r.get("storeRanking"), storeB);
        assertThat(nor.at("/totals/sales").asDouble()).isEqualTo(16_000_000.0);
        assertThat(nor.at("/totals/projectedSales").isNull()).isTrue();
        assertThat(nor.at("/totals/storesWithoutProjection").asInt()).isEqualTo(1);
        assertThat(nor.get("riskLevel").isNull()).isTrue();
        // un total con partes sin proyección no se presenta como suma
        assertThat(r.at("/company/projectedSales").isNull()).isTrue();
        assertThat(r.at("/company/confidence").isNull()).isTrue();
        assertThat(r.at("/company/storesWithoutProjection").asInt()).isEqualTo(1);
        assertThat(zone(r, "Central").at("/totals/projectedSales").isNull()).isFalse();
        assertThat(r.get("atRiskStores")).isEmpty();
    }

    @Test
    void export_tieneZonasYRanking_conLasCifrasDelJson() throws Exception {
        String token = national();
        JsonNode r = overview(token, QUERY);

        var res = mvc.perform(get("/api/v1/overview/export" + QUERY).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse();
        assertThat(res.getHeader(HttpHeaders.CONTENT_DISPOSITION)).contains("attachment").contains(".xlsx");

        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(res.getContentAsByteArray()))) {
            assertThat(wb.getNumberOfSheets()).isEqualTo(2);
            Sheet zonas = wb.getSheet("Zonas");
            Sheet ranking = wb.getSheet("Ranking");
            assertThat(zonas).isNotNull();
            assertThat(ranking).isNotNull();

            // Zonas: encabezado, una fila por zona y la fila de empresa
            for (JsonNode z : r.get("zones")) {
                Row row = findRow(zonas, z.get("zoneName").asText());
                assertThat(row.getCell(1).getNumericCellValue()).isEqualTo(z.at("/totals/sales").asDouble());
                assertThat(row.getCell(2).getNumericCellValue()).isEqualTo(z.at("/totals/goalToDate").asDouble());
                assertThat(row.getCell(3).getNumericCellValue()).isEqualTo(z.at("/totals/achievementPct").asDouble());
                assertThat(row.getCell(4).getNumericCellValue()).isEqualTo(z.at("/totals/projectedSales").asDouble());
            }
            Row company = findRow(zonas, "Total empresa");
            assertThat(company.getCell(1).getNumericCellValue()).isEqualTo(r.at("/company/sales").asDouble());

            // Ranking: en el mismo orden del JSON
            for (int i = 0; i < r.get("storeRanking").size(); i++) {
                JsonNode s = r.get("storeRanking").get(i);
                Row row = ranking.getRow(i + 1);
                assertThat(row.getCell(0).getNumericCellValue()).isEqualTo(i + 1);
                assertThat(row.getCell(1).getStringCellValue()).isEqualTo(s.get("storeName").asText());
                assertThat(row.getCell(3).getNumericCellValue()).isEqualTo(s.at("/totals/sales").asDouble());
                assertThat(row.getCell(5).getNumericCellValue()).isEqualTo(s.at("/totals/achievementPct").asDouble());
                assertThat(row.getCell(6).getNumericCellValue()).isEqualTo(s.at("/totals/projectedSales").asDouble());
            }
        }
    }

    @Test
    void export_sinReportsExport_da403() throws Exception {
        String token = login(user(Role.ADVISER));
        mvc.perform(get("/api/v1/overview/export" + QUERY).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    // ─── helpers ─────────────────────────────────────────────────────────────

    private JsonNode overview(String token, String query) throws Exception {
        String body = mvc.perform(get("/api/v1/overview" + query).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body);
    }

    private static JsonNode store(JsonNode list, Long id) {
        for (JsonNode n : list) if (n.get("storeId").asLong() == id) return n;
        throw new AssertionError("tienda " + id + " no está en " + list);
    }

    private static JsonNode zone(JsonNode r, String name) {
        for (JsonNode n : r.get("zones")) if (n.get("zoneName").asText().equals(name)) return n;
        throw new AssertionError("zona " + name + " no está");
    }

    private static Row findRow(Sheet sheet, String first) {
        for (Row row : sheet) {
            if (row.getCell(0) != null && first.equals(row.getCell(0).toString())) return row;
        }
        throw new AssertionError("fila " + first + " no está en " + sheet.getSheetName());
    }

    private Adviser adviser(String name, Store store) {
        Adviser a = new Adviser();
        a.setName(name);
        a.setLastname("Norte");
        a.setStore(store);
        return advisers.save(a);
    }

    private void summary(Adviser a, double sales) {
        MonthlySummary s = new MonthlySummary();
        s.setAdviser(a);
        s.setYear(2026);
        s.setMonth(11);
        s.setTotalSales(sales);
        summaries.save(s);
    }

    private void goal(Adviser a, double value) {
        Goal g = new Goal();
        g.setAdviser(a);
        g.setYear(2026);
        g.setMonth(11);
        g.setGoalValue(value);
        goals.save(g);
    }

    private void top(Store store, int week, String sku, int qty) {
        WeeklyTopProduct w = new WeeklyTopProduct();
        w.setStore(store);
        w.setYear(2026);
        w.setWeekNumber(week);
        w.setSku(sku);
        w.setQty(qty);
        topProducts.save(w);
    }

    private String national() throws Exception {
        return login(user(Role.NATIONAL_MANAGER));
    }

    private static int seq;

    private User user(Role role, Zone... userZones) {
        int n = ++seq;
        User u = new User();
        u.setUsername("ov" + n);
        u.setEmail("ov" + n + "@test.com");
        u.setPassword(encoder.encode(PASSWORD));
        u.setActive(true);
        u.setRole(role);
        u.setZones(new HashSet<>(List.of(userZones)));
        return users.saveAndFlush(u);
    }

    private String login(User u) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + u.getUsername() + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("jwt").asText();
    }
}
