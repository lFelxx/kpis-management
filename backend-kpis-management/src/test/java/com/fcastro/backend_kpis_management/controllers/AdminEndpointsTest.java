package com.fcastro.backend_kpis_management.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fcastro.backend_kpis_management.model.dto.admin.AdminUserRequest;
import com.fcastro.backend_kpis_management.model.entities.Store;
import com.fcastro.backend_kpis_management.model.entities.User;
import com.fcastro.backend_kpis_management.model.entities.Zone;
import com.fcastro.backend_kpis_management.model.enums.EntityStatus;
import com.fcastro.backend_kpis_management.model.enums.Permission;
import com.fcastro.backend_kpis_management.model.enums.Role;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;
import com.fcastro.backend_kpis_management.repositories.UserRepository;
import com.fcastro.backend_kpis_management.repositories.ZoneRepository;
import com.fcastro.backend_kpis_management.security.RolePermissions;
import com.fcastro.backend_kpis_management.services.AdminUserService;
import com.fcastro.backend_kpis_management.services.AppConfigService;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;

/** T20: administración de zonas, tiendas, usuarios y comisión global; lecturas STORES_VIEW. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Sql("/fixtures/tienda.sql")
class AdminEndpointsTest {

    private static final String PASSWORD = "clave123";
    private static final AtomicInteger SEQ = new AtomicInteger();

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired StoreRepository stores;
    @Autowired ZoneRepository zones;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired AppConfigService appConfig;
    @Autowired AdminUserService adminUsers;

    String platform;
    Zone zoneA, zoneB;
    Store storeA, storeB;

    @BeforeEach
    void data() throws Exception {
        platform = login("admin", "admin123"); // PLATFORM_ADMIN sembrado por AdminInitializer
        storeA = stores.findById(1L).orElseThrow();
        zoneA = storeA.getZone();
        zoneB = new Zone();
        zoneB.setName("Zona B");
        zoneB = zones.saveAndFlush(zoneB);
        storeB = new Store();
        storeB.setCode("B1");
        storeB.setName("Tienda B");
        storeB.setZone(zoneB);
        storeB = stores.saveAndFlush(storeB);
    }

    // ─── Zonas ───────────────────────────────────────────────────────────────

    @Test
    void zonas_crud() throws Exception {
        long id = body(call(post("/api/admin/zones"), platform, "{\"name\":\"Norte\"}").andExpect(status().isCreated()))
                .get("id").asLong();
        call(get("/api/admin/zones"), platform, null).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + id + ")].name").value("Norte"));
        call(put("/api/admin/zones/" + id), platform, "{\"name\":\"Norte 2\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Norte 2"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        call(post("/api/admin/zones"), platform, "{\"name\":\"Zona B\"}").andExpect(status().isConflict());
        call(post("/api/admin/zones"), platform, "{\"name\":\" \"}").andExpect(status().isBadRequest());

        // Borrado = desactivar (zone.status), nunca borrado físico
        call(delete("/api/admin/zones/" + id), platform, null).andExpect(status().isNoContent());
        assertThat(zones.findById(id).orElseThrow().getStatus()).isEqualTo(EntityStatus.INACTIVE);
        call(put("/api/admin/zones/" + id), platform, "{\"name\":\"Norte 2\",\"status\":\"ACTIVE\"}")
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        call(delete("/api/admin/zones/999999"), platform, null).andExpect(status().isNotFound());
    }

    // ─── Tiendas ─────────────────────────────────────────────────────────────

    @Test
    void tienda_guardaUbicacion_yExigeAmbasCoordenadas() throws Exception {
        String ok = "{\"code\":\"090\",\"name\":\"Con mapa\",\"zoneId\":" + zoneB.getId() + ",\"latitude\":4.6097,\"longitude\":-74.0817}";
        call(post("/api/admin/stores"), platform, ok).andExpect(status().isCreated())
                .andExpect(jsonPath("$.latitude").value(4.6097))
                .andExpect(jsonPath("$.longitude").value(-74.0817));
        call(post("/api/admin/stores"), platform,
                "{\"code\":\"091\",\"name\":\"Media\",\"zoneId\":" + zoneB.getId() + ",\"latitude\":4.6}")
                .andExpect(status().isBadRequest());
        call(post("/api/admin/stores"), platform,
                "{\"code\":\"092\",\"name\":\"Fuera\",\"zoneId\":" + zoneB.getId() + ",\"latitude\":95,\"longitude\":0}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void tiendas_crud() throws Exception {
        String req = "{\"code\":\"077\",\"name\":\"Nueva\",\"zoneId\":" + zoneB.getId() + ",\"commissionThresholdPct\":75}";
        long id = body(call(post("/api/admin/stores"), platform, req).andExpect(status().isCreated())
                .andExpect(jsonPath("$.zoneId").value(zoneB.getId()))
                .andExpect(jsonPath("$.zoneName").value("Zona B"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.commissionThresholdPct").value(75.0))).get("id").asLong();
        call(get("/api/admin/stores"), platform, null).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + id + ")].code").value("077"));

        call(put("/api/admin/stores/" + id), platform,
                "{\"code\":\"078\",\"name\":\"Renombrada\",\"zoneId\":" + zoneA.getId() + ",\"commissionThresholdPct\":null}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("078"))
                .andExpect(jsonPath("$.zoneId").value(zoneA.getId()))
                .andExpect(jsonPath("$.commissionThresholdPct").doesNotExist());

        // Únicos → 409; datos inválidos → 400
        call(post("/api/admin/stores"), platform, "{\"code\":\"036\",\"name\":\"Otra\",\"zoneId\":" + zoneA.getId() + "}")
                .andExpect(status().isConflict());
        call(put("/api/admin/stores/" + id), platform, "{\"code\":\"078\",\"name\":\"Tienda B\",\"zoneId\":" + zoneA.getId() + "}")
                .andExpect(status().isConflict());
        call(post("/api/admin/stores"), platform, "{\"code\":\"079\",\"name\":\"X\",\"zoneId\":999999}")
                .andExpect(status().isBadRequest());
        call(post("/api/admin/stores"), platform,
                "{\"code\":\"079\",\"name\":\"X\",\"zoneId\":" + zoneA.getId() + ",\"commissionThresholdPct\":-1}")
                .andExpect(status().isBadRequest());
        call(post("/api/admin/stores"), platform,
                "{\"code\":\"079\",\"name\":\"X\",\"zoneId\":" + zoneA.getId() + ",\"commissionThresholdPct\":101}")
                .andExpect(status().isBadRequest());

        // Borrado = desactivar (store.status); la tienda desaparece de las tiendas visibles
        call(delete("/api/admin/stores/" + storeB.getId()), platform, null).andExpect(status().isNoContent());
        assertThat(stores.findById(storeB.getId()).orElseThrow().getStatus()).isEqualTo(EntityStatus.INACTIVE);
        call(get("/api/stores"), platform, null).andExpect(jsonPath("$[?(@.id==" + storeB.getId() + ")]").isEmpty());
    }

    @Test
    void companyAdmin_noGestionaTiendasNiUsuariosNiConfig_403() throws Exception {
        String company = login(user(Role.COMPANY_ADMIN, null));
        call(post("/api/admin/stores"), company, "{\"code\":\"090\",\"name\":\"X\",\"zoneId\":" + zoneA.getId() + "}")
                .andExpect(status().isForbidden());
        call(get("/api/admin/stores"), company, null).andExpect(status().isForbidden());
        call(post("/api/admin/zones"), company, "{\"name\":\"X\"}").andExpect(status().isForbidden());
        call(post("/api/admin/users"), company, userJson("esc1", "PLATFORM_ADMIN", null, null))
                .andExpect(status().isForbidden());
        call(get("/api/admin/config/commission"), company, null).andExpect(status().isForbidden());
        call(post("/api/admin/config/commission/apply-to-all"), company, null).andExpect(status().isForbidden());
        // Pero sí ve zonas y tiendas (STORES_VIEW)
        call(get("/api/stores"), company, null).andExpect(status().isOk());
        call(get("/api/zones"), company, null).andExpect(status().isOk());
    }

    // ─── Usuarios ────────────────────────────────────────────────────────────

    @Test
    void usuarios_crud_sinPasswordEnRespuestas() throws Exception {
        MockHttpServletRequestBuilder create = post("/api/admin/users");
        String created = call(create, platform, userJson("tienda1", "STORE_ADMIN", storeA.getId(), null))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STORE_ADMIN"))
                .andExpect(jsonPath("$.storeId").value(storeA.getId()))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        assertNoPassword(created);
        long id = json.readTree(created).get("id").asLong();
        assertThat(encoder.matches(PASSWORD, users.findById(id).orElseThrow().getPassword())).isTrue();
        login("tienda1", PASSWORD);

        String list = call(get("/api/admin/users"), platform, null).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + id + ")].username").value("tienda1"))
                .andReturn().getResponse().getContentAsString();
        assertNoPassword(list);

        String updated = call(put("/api/admin/users/" + id), platform,
                "{\"username\":\"coord1\",\"email\":\"coord1@test.com\",\"role\":\"ZONE_COORDINATOR\",\"zoneIds\":["
                        + zoneA.getId() + "," + zoneB.getId() + "],\"storeId\":" + storeA.getId() + "}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ZONE_COORDINATOR"))
                .andExpect(jsonPath("$.storeId").doesNotExist()) // un coordinador no lleva tienda
                .andExpect(jsonPath("$.zoneIds.length()").value(2))
                .andReturn().getResponse().getContentAsString();
        assertNoPassword(updated);

        call(post("/api/admin/users"), platform, userJson("coord1", "NATIONAL_MANAGER", null, null))
                .andExpect(status().isConflict());

        // Borrado lógico: active=false, y ya no puede iniciar sesión
        call(delete("/api/admin/users/" + id), platform, null).andExpect(status().isNoContent());
        assertThat(users.findById(id).orElseThrow().getActive()).isFalse();
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"coord1\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void usuarioDesactivado_suTokenDejaDeServirAlInstante() throws Exception {
        User u = user(Role.NATIONAL_MANAGER, null);
        String token = login(u);
        call(get("/api/me"), token, null).andExpect(status().isOk());
        call(delete("/api/admin/users/" + u.getId()), platform, null).andExpect(status().isNoContent());
        call(get("/api/me"), token, null).andExpect(status().isUnauthorized());
    }

    @Test
    void usuarios_validaCamposPorRol_400() throws Exception {
        call(post("/api/admin/users"), platform, userJson("u400a", "STORE_ADMIN", null, null)).andExpect(status().isBadRequest());
        call(post("/api/admin/users"), platform, userJson("u400b", "ADVISER", null, null)).andExpect(status().isBadRequest());
        call(post("/api/admin/users"), platform, userJson("u400c", "ZONE_COORDINATOR", null, List.of()))
                .andExpect(status().isBadRequest());
        call(post("/api/admin/users"), platform, userJson("u400d", "STORE_ADMIN", 999999L, null)).andExpect(status().isBadRequest());
        call(post("/api/admin/users"), platform, userJson("u400e", "ZONE_COORDINATOR", null, List.of(999999L)))
                .andExpect(status().isBadRequest());
        call(post("/api/admin/users"), platform,
                "{\"username\":\"u400f\",\"email\":\"u400f@test.com\",\"role\":\"NATIONAL_MANAGER\"}") // sin password
                .andExpect(status().isBadRequest());
    }

    @Test
    void noPuedeDesactivarseNiBorrarseNiCambiarseElRolASiMismo() throws Exception {
        Long me = users.findByUsername("admin").orElseThrow().getId();
        call(delete("/api/admin/users/" + me), platform, null).andExpect(status().isBadRequest());
        call(put("/api/admin/users/" + me), platform,
                "{\"username\":\"admin\",\"email\":\"admin@test.com\",\"role\":\"PLATFORM_ADMIN\",\"active\":false}")
                .andExpect(status().isBadRequest());
        call(put("/api/admin/users/" + me), platform,
                "{\"username\":\"admin\",\"email\":\"admin@test.com\",\"role\":\"NATIONAL_MANAGER\"}")
                .andExpect(status().isBadRequest());
        assertThat(users.findById(me).orElseThrow().getActive()).isTrue();
    }

    @Test
    void resetPassword_devuelveTemporalUnaVez_yLaAnteriorDejaDeServir() throws Exception {
        User u = user(Role.STORE_ADMIN, storeA);
        String res = call(post("/api/admin/users/" + u.getId() + "/reset-password"), platform, null)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String temp = json.readTree(res).get("temporaryPassword").asText();
        assertThat(temp).hasSizeGreaterThanOrEqualTo(12);
        assertThat(res).doesNotContain("$2a$").doesNotContain("\"password\"");

        login(u.getUsername(), temp);
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + u.getUsername() + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isUnauthorized());
        // Y no aparece en el listado
        assertThat(call(get("/api/admin/users"), platform, null).andReturn().getResponse().getContentAsString())
                .doesNotContain(temp);
    }

    /**
     * Escalada: hoy solo PLATFORM_ADMIN tiene STORES_MANAGE, así que se simula el cambio previsto en la §6.2
     * (COMPANY_ADMIN + STORES_MANAGE) con un principal construido a mano.
     */
    @Test
    void escalada_companyAdminConStoresManage_noCreaNiTocaRolesSuperiores_403() {
        var perms = new HashSet<>(RolePermissions.of(Role.COMPANY_ADMIN));
        perms.add(Permission.STORES_MANAGE);
        User callerEntity = user(Role.COMPANY_ADMIN, null);
        UserDetailsImpl caller = new UserDetailsImpl(callerEntity.getId(), callerEntity.getUsername(), callerEntity.getEmail(),
                null, true, Role.COMPANY_ADMIN, perms.stream().map(p -> new SimpleGrantedAuthority(p.name())).toList(), false);
        Long platformId = users.findByUsername("admin").orElseThrow().getId();

        assertThatThrownBy(() -> adminUsers.create(caller, req("esc2", Role.PLATFORM_ADMIN, null, null)))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> adminUsers.update(caller, platformId, req("admin", Role.NATIONAL_MANAGER, null, null)))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> adminUsers.resetPassword(caller, platformId)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> adminUsers.delete(caller, platformId)).isInstanceOf(AccessDeniedException.class);
        User manager = user(Role.NATIONAL_MANAGER, null);
        assertThatThrownBy(() -> adminUsers.update(caller, manager.getId(), req(manager.getUsername(), Role.PLATFORM_ADMIN, null, null)))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(users.findById(manager.getId()).orElseThrow().getRole()).isEqualTo(Role.NATIONAL_MANAGER);

        // Lo que no supera sus propios permisos sí puede
        assertThat(adminUsers.create(caller, req("ok1", Role.COMPANY_ADMIN, null, null)).role()).isEqualTo(Role.COMPANY_ADMIN);
        assertThat(adminUsers.create(caller, req("ok2", Role.STORE_ADMIN, storeA.getId(), null)).role()).isEqualTo(Role.STORE_ADMIN);
    }

    // ─── Comisión global ─────────────────────────────────────────────────────

    @Test
    void config_leerActualizarYValidar() throws Exception {
        storeB.setCommissionThresholdPct(70.0);
        stores.saveAndFlush(storeB);
        call(get("/api/admin/config/commission"), platform, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.basePct").value(1.2))
                .andExpect(jsonPath("$.thresholdPct").value(80))
                .andExpect(jsonPath("$.storesWithOwnThreshold.length()").value(1))
                .andExpect(jsonPath("$.storesWithOwnThreshold[0].id").value(storeB.getId()))
                .andExpect(jsonPath("$.storesWithOwnThreshold[0].commissionThresholdPct").value(70.0));

        call(put("/api/admin/config/commission"), platform, "{\"basePct\":1.5,\"thresholdPct\":85}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.basePct").value(1.5));
        assertThat(appConfig.commissionBasePct()).isEqualByComparingTo("1.5");
        assertThat(appConfig.commissionThresholdPct(storeA.getId())).isEqualTo(85.0);
        assertThat(appConfig.commissionThresholdPct(storeB.getId())).isEqualTo(70.0);

        call(put("/api/admin/config/commission"), platform, "{\"basePct\":-1,\"thresholdPct\":85}").andExpect(status().isBadRequest());
        call(put("/api/admin/config/commission"), platform, "{\"basePct\":1.5,\"thresholdPct\":150}").andExpect(status().isBadRequest());
        call(put("/api/admin/config/commission"), platform, "{\"basePct\":101,\"thresholdPct\":80}").andExpect(status().isBadRequest());
        call(put("/api/admin/config/commission"), platform, "{\"thresholdPct\":80}").andExpect(status().isBadRequest());
        assertThat(appConfig.commissionBasePct()).isEqualByComparingTo("1.5");
    }

    @Test
    void applyToAll_dejaTodosLosUmbralesEnNull() throws Exception {
        storeA.setCommissionThresholdPct(60.0);
        storeB.setCommissionThresholdPct(90.0);
        stores.saveAndFlush(storeA);
        stores.saveAndFlush(storeB);

        call(post("/api/admin/config/commission/apply-to-all"), platform, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.storesWithOwnThreshold.length()").value(0));
        assertThat(stores.findAll()).extracting(Store::getCommissionThresholdPct).containsOnlyNulls();
        assertThat(appConfig.commissionThresholdPct(storeB.getId())).isEqualTo(80.0);
    }

    // ─── Lecturas STORES_VIEW ────────────────────────────────────────────────

    @Test
    void coordinador_veSoloTiendasYZonasDeSusZonas() throws Exception {
        User coord = user(Role.ZONE_COORDINATOR, null);
        coord.getZones().add(zoneB);
        users.saveAndFlush(coord);
        String token = login(coord);

        call(get("/api/stores"), token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(storeB.getId()))
                .andExpect(jsonPath("$[0].zoneName").value("Zona B"));
        call(get("/api/zones"), token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(zoneB.getId()));
        call(get("/api/admin/stores"), token, null).andExpect(status().isForbidden());
    }

    @Test
    void gerenteNacional_veTodas_storeAdmin_403() throws Exception {
        String national = login(user(Role.NATIONAL_MANAGER, null));
        call(get("/api/stores"), national, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        call(get("/api/zones"), national, null).andExpect(jsonPath("$.length()").value(2));

        String storeAdmin = login(user(Role.STORE_ADMIN, storeA));
        call(get("/api/stores"), storeAdmin, null).andExpect(status().isForbidden());
        call(get("/api/zones"), storeAdmin, null).andExpect(status().isForbidden());
    }

    // ─── helpers ─────────────────────────────────────────────────────────────

    private static AdminUserRequest req(String username, Role role, Long storeId, List<Long> zoneIds) {
        return new AdminUserRequest(username, username + "@test.com", PASSWORD, role, storeId, zoneIds, null);
    }

    private static String userJson(String username, String role, Long storeId, List<Long> zoneIds) {
        return "{\"username\":\"" + username + "\",\"email\":\"" + username + "@test.com\",\"password\":\"" + PASSWORD
                + "\",\"role\":\"" + role + "\"" + (storeId != null ? ",\"storeId\":" + storeId : "")
                + (zoneIds != null ? ",\"zoneIds\":" + zoneIds : "") + "}";
    }

    private static void assertNoPassword(String body) {
        assertThat(body).doesNotContain("\"password\"").doesNotContain("$2a$").doesNotContain(PASSWORD);
    }

    private ResultActions call(MockHttpServletRequestBuilder b, String token, String content) throws Exception {
        b.header("Authorization", "Bearer " + token);
        if (content != null) b.contentType(MediaType.APPLICATION_JSON).content(content);
        return mvc.perform(b);
    }

    private JsonNode body(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private User user(Role role, Store store) {
        int n = SEQ.incrementAndGet();
        User u = new User();
        u.setUsername("adm" + n);
        u.setEmail("adm" + n + "@test.com");
        u.setPassword(encoder.encode(PASSWORD));
        u.setActive(true);
        u.setRole(role);
        u.setStore(store);
        return users.saveAndFlush(u);
    }

    private String login(User u) throws Exception {
        return login(u.getUsername(), PASSWORD);
    }

    private String login(String username, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("jwt").asText();
    }
}
