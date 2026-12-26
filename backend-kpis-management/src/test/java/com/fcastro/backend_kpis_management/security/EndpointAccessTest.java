package com.fcastro.backend_kpis_management.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fcastro.backend_kpis_management.client.MlServiceClient;
import com.fcastro.backend_kpis_management.model.entities.User;
import com.fcastro.backend_kpis_management.model.entities.Zone;
import com.fcastro.backend_kpis_management.model.enums.Role;
import com.fcastro.backend_kpis_management.repositories.UserRepository;
import com.fcastro.backend_kpis_management.repositories.ZoneRepository;

/**
 * Red de seguridad F4: recorre TODOS los handlers MVC y exige que cada uno esté en la matriz de acceso por tienda
 * o en la lista explícita de endpoints sin tienda. Tienda objetivo = La Estación (zona A, fixture completo).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Sql("/fixtures/la_estacion_2026_11.sql")
class EndpointAccessTest {

    private static final String PASSWORD = "clave123";
    private static final String BASE = "/api/v1";
    private static final AtomicInteger SEQ = new AtomicInteger();

    /** @param key "MÉTODO patrón" tal como lo registra Spring; url/body admiten @ADV@ @SCH@ @SLOT@ @TPL@ @RULE@. */
    record Ep(String key, String url, String body, boolean multipart) {
        boolean write() { return !key.startsWith("GET "); }
        @Override public String toString() { return key; }
    }

    private static Ep ep(String key, String url, String body) { return new Ep(key, url, body, false); }

    /** (a) Endpoints de negocio con alcance por tienda. */
    static final java.util.List<Ep> SCOPED = java.util.List.of(
            ep("GET /api/advisers", "/api/advisers", null),
            ep("GET /api/advisers/{id}", "/api/advisers/@ADV@", null),
            ep("GET /api/advisers/{id}/commissions/monthly", "/api/advisers/@ADV@/commissions/monthly?year=2026", null),
            ep("POST /api/advisers", "/api/advisers", "{\"name\":\"Nuevo\",\"lastName\":\"Asesor\"}"),
            ep("PUT /api/advisers/{id}", "/api/advisers/@ADV@", "{\"name\":\"Otro\",\"lastName\":\"Nombre\"}"),
            ep("DELETE /api/advisers/{id}", "/api/advisers/@ADV@", null),
            new Ep("POST /api/v1/adviser-sales-report/upload", BASE + "/adviser-sales-report/upload", null, true),
            ep("GET /api/v1/adviser-sales-report", BASE + "/adviser-sales-report?year=2026&month=11", null),
            new Ep("POST /api/v1/budget-template/upload", BASE + "/budget-template/upload?year=2026&month=11", null, true),
            ep("GET /api/v1/budget-template/{year}/{month}", BASE + "/budget-template/2026/11", null),
            ep("PUT /api/v1/budget-template/{year}/{month}/day/{date}/advisers",
                    BASE + "/budget-template/2026/11/day/2026-11-05/advisers", "{\"adviserCount\":1}"),
            ep("PUT /api/v1/budget-template/{year}/{month}/day/{date}/reset-override",
                    BASE + "/budget-template/2026/11/day/2026-11-05/reset-override", null),
            ep("POST /api/v1/budget-template/{year}/{month}/day/{date}/exclusions/{adviserId}",
                    BASE + "/budget-template/2026/11/day/2026-11-05/exclusions/@ADV@", null),
            ep("PUT /api/goals/{adviserId}", "/api/goals/@ADV@", "{\"adviserId\":@ADV@,\"year\":2026,\"month\":11,\"goal\":1000}"),
            ep("PUT /api/goals/all", "/api/goals/all", "{\"year\":2026,\"month\":11,\"goal\":1000}"),
            ep("GET /api/metrics/dashboard", "/api/metrics/dashboard?year=2026&month=11&cutoffDate=2026-11-15", null),
            ep("GET /api/metrics/daily-pulse", "/api/metrics/daily-pulse?year=2026&month=11", null),
            ep("PUT /api/monthly-summary/by-adviser/{adviserId}", "/api/monthly-summary/by-adviser/@ADV@",
                    "{\"year\":2026,\"month\":11,\"totalSales\":1000}"),
            ep("GET /api/predictions/closing/{adviserId}", "/api/predictions/closing/@ADV@?year=2026&month=11", null),
            ep("GET /api/predictions/risk/{adviserId}", "/api/predictions/risk/@ADV@?year=2026&month=11", null),
            ep("GET /api/predictions/store-closing", "/api/predictions/store-closing?year=2026&month=11", null),
            ep("GET /api/predictions/patterns/{adviserId}", "/api/predictions/patterns/@ADV@", null),
            ep("GET /api/predictions/anomalies/{adviserId}", "/api/predictions/anomalies/@ADV@?year=2026&month=11", null),
            ep("GET /api/predictions/insights/{adviserId}", "/api/predictions/insights/@ADV@?year=2026&month=11", null),
            ep("POST /api/sales/add", "/api/sales/add", "{\"adviserId\":@ADV@,\"saleDate\":\"2026-11-10\",\"amount\":100}"),
            ep("GET /api/v1/schedule", BASE + "/schedule", null),
            ep("GET /api/v1/schedule/{id}", BASE + "/schedule/@SCH@", null),
            ep("POST /api/v1/schedule", BASE + "/schedule?weekStart=2026-10-26", null),
            ep("PUT /api/v1/schedule/slots/{slotId}", BASE + "/schedule/slots/@SLOT@", "{\"isRestDay\":true}"),
            ep("POST /api/v1/schedule/{id}/generate", BASE + "/schedule/@SCH@/generate", null),
            ep("PUT /api/v1/schedule/{id}/publish", BASE + "/schedule/@SCH@/publish", null),
            ep("PUT /api/v1/schedule/{id}/unpublish", BASE + "/schedule/@SCH@/unpublish", null),
            ep("GET /api/v1/schedule/{id}/export", BASE + "/schedule/@SCH@/export", null),
            ep("DELETE /api/v1/schedule/{id}/slots", BASE + "/schedule/@SCH@/slots", null),
            ep("PUT /api/v1/schedule/team-order", BASE + "/schedule/team-order", "{\"adviserIds\":[@ADV@]}"),
            ep("GET /api/v1/schedule/config", BASE + "/schedule/config", null),
            ep("PUT /api/v1/schedule/config", BASE + "/schedule/config", "{\"lunchMinutes\":30}"),
            ep("GET /api/v1/shift-templates", BASE + "/shift-templates", null),
            ep("POST /api/v1/shift-templates", BASE + "/shift-templates",
                    "{\"name\":\"Nuevo\",\"startTime\":\"09:00\",\"endTime\":\"17:00\"}"),
            ep("PUT /api/v1/shift-templates/{id}", BASE + "/shift-templates/@TPL@", "{\"name\":\"Editado\"}"),
            ep("DELETE /api/v1/shift-templates/{id}", BASE + "/shift-templates/@TPL@", null),
            ep("GET /api/v1/generation-rules", BASE + "/generation-rules", null),
            ep("POST /api/v1/generation-rules", BASE + "/generation-rules", "{\"shiftTemplateId\":@TPL@}"),
            ep("PUT /api/v1/generation-rules/{id}", BASE + "/generation-rules/@RULE@", "{\"advisersPerDay\":2}"),
            ep("DELETE /api/v1/generation-rules/{id}", BASE + "/generation-rules/@RULE@", null));

    /** (b) Endpoints sin tienda: clave → motivo. */
    static final Map<String, String> NO_STORE = Map.ofEntries(
            Map.entry("POST /api/auth/login", "público: autentica, aún no hay usuario ni tienda"),
            Map.entry("GET /api/app/info", "público: versión de la aplicación"),
            Map.entry("GET /api/me", "datos del propio usuario autenticado"),
            Map.entry("PUT /api/me/password", "cambio de la contraseña propia (cualquier autenticado)"),
            Map.entry("GET /api/test-current-store", "solo de test (CurrentStoreProbeController)"),
            // Administración de plataforma (§6.4: única excepción al filtro de tienda), STORES_MANAGE
            Map.entry("GET /api/admin/zones", "admin de plataforma: zonas de toda la empresa (STORES_MANAGE)"),
            Map.entry("POST /api/admin/zones", "admin de plataforma: alta de zona (STORES_MANAGE)"),
            Map.entry("PUT /api/admin/zones/{id}", "admin de plataforma: edición de zona (STORES_MANAGE)"),
            Map.entry("DELETE /api/admin/zones/{id}", "admin de plataforma: desactiva la zona (STORES_MANAGE)"),
            Map.entry("GET /api/admin/stores", "admin de plataforma: todas las tiendas, también inactivas (STORES_MANAGE)"),
            Map.entry("POST /api/admin/stores", "admin de plataforma: alta de tienda (STORES_MANAGE)"),
            Map.entry("PUT /api/admin/stores/{id}", "admin de plataforma: edición de tienda (STORES_MANAGE)"),
            Map.entry("DELETE /api/admin/stores/{id}", "admin de plataforma: desactiva la tienda (STORES_MANAGE)"),
            Map.entry("GET /api/admin/users", "admin de plataforma: usuarios (STORES_MANAGE)"),
            Map.entry("POST /api/admin/users", "admin de plataforma: alta de usuario, sin escalada de rol (STORES_MANAGE)"),
            Map.entry("PUT /api/admin/users/{id}", "admin de plataforma: edición de usuario, sin escalada de rol (STORES_MANAGE)"),
            Map.entry("DELETE /api/admin/users/{id}", "admin de plataforma: desactiva el usuario (STORES_MANAGE)"),
            Map.entry("POST /api/admin/users/{id}/reset-password", "admin de plataforma: contraseña temporal (STORES_MANAGE)"),
            Map.entry("GET /api/admin/config/commission", "configuración global de comisión (GLOBAL_CONFIG)"),
            Map.entry("PUT /api/admin/config/commission", "configuración global de comisión (GLOBAL_CONFIG)"),
            Map.entry("POST /api/admin/config/commission/apply-to-all", "borra los umbrales propios de las tiendas (GLOBAL_CONFIG)"),
            // Catálogo para selectores: ya filtrado por visibleStoreIds, no recibe tienda
            Map.entry("GET /api/stores", "tiendas visibles del usuario (STORES_VIEW, filtrado por visibleStoreIds)"),
            Map.entry("GET /api/zones", "zonas de las tiendas visibles (STORES_VIEW, filtrado por visibleStoreIds)"),
            // Dashboard central (T24): multi-tienda, sin @CurrentStore; zoneId/storeIds se intersectan con visibleStoreIds
            Map.entry("GET /api/v1/overview", "dashboard central: tiendas visibles ∩ filtros zoneId/storeIds (DATA_READ)"),
            Map.entry("GET /api/v1/overview/export", "Excel del dashboard central, mismo alcance que el JSON (REPORTS_EXPORT)"));

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired @org.springframework.beans.factory.annotation.Qualifier("requestMappingHandlerMapping")
    RequestMappingHandlerMapping handlerMapping;
    @Autowired UserRepository users;
    @Autowired ZoneRepository zones;
    @Autowired com.fcastro.backend_kpis_management.repositories.StoreRepository stores;
    @Autowired PasswordEncoder encoder;
    // deep stubs: insights desempaqueta las partes del cliente, un mock simple devolvería null
    @MockitoBean(answers = org.mockito.Answers.RETURNS_DEEP_STUBS) MlServiceClient mlServiceClient;

    static final Long STORE_A = 1L;
    String coordinatorB, national;
    Map<String, String> ids;

    @BeforeEach
    void data() throws Exception {
        Zone zoneB = new Zone();
        zoneB.setName("B-" + SEQ.incrementAndGet());
        zoneB = zones.save(zoneB);
        coordinatorB = login(user(Role.ZONE_COORDINATOR, zoneB));
        national = login(user(Role.NATIONAL_MANAGER));
        String admin = login(user(Role.COMPANY_ADMIN));

        // Datos de la tienda A para que las lecturas del gerente nacional devuelvan 2xx
        var schedule = body(mvc.perform(withStore(post(BASE + "/schedule?weekStart=2026-10-26"), admin)).andReturn());
        var tpl = body(mvc.perform(withStore(post(BASE + "/shift-templates"), admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Apertura\",\"startTime\":\"09:00\",\"endTime\":\"17:00\"}")).andReturn());
        var rule = body(mvc.perform(withStore(post(BASE + "/generation-rules"), admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"shiftTemplateId\":" + tpl.get("id").asLong() + "}")).andReturn());
        ids = Map.of("@ADV@", "1", "@SCH@", schedule.get("id").asText(), "@SLOT@", schedule.get("slots").get(0).get("id").asText(),
                "@TPL@", tpl.get("id").asText(), "@RULE@", rule.get("id").asText());
    }

    @Test
    void todoEndpointEstaClasificado() {
        Set<String> actual = new TreeSet<>();
        for (var e : handlerMapping.getHandlerMethods().entrySet()) {
            if (e.getValue().getBeanType().getName().startsWith("org.springframework")) continue; // error, actuator
            RequestMappingInfo info = e.getKey();
            // Sin método HTTP el handler acepta cualquiera y escaparía a la matriz "MÉTODO patrón"
            assertThat(info.getMethodsCondition().getMethods())
                    .as("handler sin método HTTP explícito: %s", e.getValue()).isNotEmpty();
            for (String pattern : info.getPathPatternsCondition().getPatternValues()) {
                for (var m : info.getMethodsCondition().getMethods()) actual.add(m.name() + " " + pattern);
            }
        }
        Set<String> clasificados = new TreeSet<>(NO_STORE.keySet());
        SCOPED.forEach(e -> clasificados.add(e.key()));

        assertThat(actual).as("endpoints sin clasificar en la matriz (añádelos a SCOPED o NO_STORE)")
                .isSubsetOf(clasificados);
        assertThat(clasificados).as("entradas de la matriz que ya no existen").isSubsetOf(actual);
    }

    static Stream<Ep> scoped() { return SCOPED.stream(); }

    @ParameterizedTest
    @MethodSource("scoped")
    void coordinadorDeOtraZona_da403(Ep ep) throws Exception {
        mvc.perform(withStore(request(ep), coordinatorB)).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @MethodSource("scoped")
    void gerenteNacional_leeConDosXX_yNoEscribe(Ep ep) throws Exception {
        var res = mvc.perform(withStore(request(ep), national));
        if (ep.write()) res.andExpect(status().isForbidden());
        else res.andExpect(status().is2xxSuccessful());
    }

    /** T24: el dashboard central no da 403 por tienda: un coordinador de otra zona recibe solo lo suyo (aquí, nada). */
    @Test
    void overview_coordinadorDeOtraZona_noVeLaTiendaA() throws Exception {
        String body = mvc.perform(get("/api/v1/overview?year=2026&month=11&cutoffDate=2026-11-15&storeIds=" + STORE_A)
                        .header("Authorization", "Bearer " + coordinatorB))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(json.readTree(body).get("storeRanking")).isEmpty();
    }

    /** El coordinador de su propia zona ve el horario de la tienda pero no lo modifica (ni turnos ni reglas). */
    @Test
    void coordinadorDeSuZona_veHorarios_peroNoLosEdita() throws Exception {
        Zone zoneA = stores.findById(STORE_A).orElseThrow().getZone();
        String coordinatorA = login(user(Role.ZONE_COORDINATOR, zoneA));
        mvc.perform(withStore(get(fill(BASE + "/schedule/@SCH@")), coordinatorA)).andExpect(status().isOk());
        mvc.perform(withStore(post(BASE + "/schedule?weekStart=2026-11-02"), coordinatorA)).andExpect(status().isForbidden());
        mvc.perform(withStore(put(fill(BASE + "/schedule/slots/@SLOT@")), coordinatorA).contentType(MediaType.APPLICATION_JSON)
                .content("{\"isRestDay\":true}")).andExpect(status().isForbidden());
        mvc.perform(withStore(delete(fill(BASE + "/shift-templates/@TPL@")), coordinatorA)).andExpect(status().isForbidden());
        // El resto de su escritura (p. ej. metas) sigue permitida: la regla es solo para horarios
        mvc.perform(withStore(get("/api/advisers"), coordinatorA)).andExpect(status().isOk());
    }

    // ─── helpers ─────────────────────────────────────────────────────────────

    private MockHttpServletRequestBuilder request(Ep ep) {
        String url = fill(ep.url());
        MockHttpServletRequestBuilder b;
        if (ep.multipart()) {
            b = multipart(url).file(new MockMultipartFile("file", "x.csv", "text/csv", "a\n".getBytes()));
        } else {
            b = MockMvcRequestBuilders.request(HttpMethod.valueOf(ep.key().substring(0, ep.key().indexOf(' '))), url);
        }
        if (ep.body() != null) b.contentType(MediaType.APPLICATION_JSON).content(fill(ep.body()));
        return b;
    }

    private String fill(String s) {
        for (var e : ids.entrySet()) s = s.replace(e.getKey(), e.getValue());
        return s;
    }

    private static MockHttpServletRequestBuilder withStore(MockHttpServletRequestBuilder b, String token) {
        return b.header("Authorization", "Bearer " + token).header(CurrentStoreArgumentResolver.HEADER, STORE_A);
    }

    private User user(Role role, Zone... userZones) {
        int n = SEQ.incrementAndGet();
        User u = new User();
        u.setUsername("ep" + n);
        u.setEmail("ep" + n + "@test.com");
        u.setPassword(encoder.encode(PASSWORD));
        u.setActive(true);
        u.setRole(role);
        u.setZones(new java.util.HashSet<>(java.util.List.of(userZones)));
        return users.saveAndFlush(u);
    }

    private String login(User u) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + u.getUsername() + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("jwt").asText();
    }

    private com.fasterxml.jackson.databind.JsonNode body(org.springframework.test.web.servlet.MvcResult r) throws Exception {
        assertThat(r.getResponse().getStatus()).as(r.getResponse().getContentAsString()).isBetween(200, 299);
        return json.readTree(r.getResponse().getContentAsString());
    }
}
