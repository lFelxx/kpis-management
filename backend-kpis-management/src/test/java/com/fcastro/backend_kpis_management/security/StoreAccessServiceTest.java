package com.fcastro.backend_kpis_management.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fcastro.backend_kpis_management.model.entities.Store;
import com.fcastro.backend_kpis_management.model.entities.User;
import com.fcastro.backend_kpis_management.model.entities.Zone;
import com.fcastro.backend_kpis_management.model.enums.EntityStatus;
import com.fcastro.backend_kpis_management.model.enums.Role;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;
import com.fcastro.backend_kpis_management.repositories.UserRepository;
import com.fcastro.backend_kpis_management.repositories.ZoneRepository;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;

/**
 * Control de acceso por tienda (spec §6.4). Dos zonas: zona A (tiendas a1 y a2 activas, a3 inactiva), zona B (b1).
 * Transaccional: cada test deja la BD como la encontró.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class StoreAccessServiceTest {

    private static final String PASSWORD = "clave123";
    private static final AtomicInteger SEQ = new AtomicInteger();

    @Autowired StoreAccessService access;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired StoreRepository stores;
    @Autowired ZoneRepository zones;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;

    Zone zoneA, zoneB;
    Store a1, a2, a3Inactive, b1;

    @BeforeEach
    void data() {
        zoneA = zone("A");
        zoneB = zone("B");
        a1 = store(zoneA, EntityStatus.ACTIVE);
        a2 = store(zoneA, EntityStatus.ACTIVE);
        a3Inactive = store(zoneA, EntityStatus.INACTIVE);
        b1 = store(zoneB, EntityStatus.ACTIVE);
    }

    // ─── Matriz rol × tienda ─────────────────────────────────────────────────

    @Test
    void rolesConVerTodas_ven_todasLasActivas_yNingunaInactiva() {
        for (Role role : new Role[] {Role.PLATFORM_ADMIN, Role.COMPANY_ADMIN, Role.NATIONAL_MANAGER}) {
            UserDetailsImpl u = principal(role, null);
            assertThat(access.visibleStoreIds(u)).contains(a1.getId(), a2.getId(), b1.getId())
                    .doesNotContain(a3Inactive.getId());
        }
    }

    @Test
    void coordinador_ve_soloTiendasActivasDeSusZonas() {
        UserDetailsImpl u = principal(Role.ZONE_COORDINATOR, null, zoneA);
        assertThat(access.visibleStoreIds(u)).containsExactlyInAnyOrder(a1.getId(), a2.getId());
        assertThatCode(() -> access.requireStore(u, a1.getId())).doesNotThrowAnyException();
        assertThatThrownBy(() -> access.requireStore(u, b1.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> access.requireStore(u, a3Inactive.getId())).isInstanceOf(AccessDeniedException.class);

        UserDetailsImpl both = principal(Role.ZONE_COORDINATOR, null, zoneA, zoneB);
        assertThat(access.visibleStoreIds(both)).containsExactlyInAnyOrder(a1.getId(), a2.getId(), b1.getId());
    }

    @Test
    void tiendaNoVisible_responde403ConMensajeDistintoDelDePermisos() {
        UserDetailsImpl u = principal(Role.ZONE_COORDINATOR, null, zoneA);
        assertThatThrownBy(() -> access.requireStore(u, b1.getId()))
                .isInstanceOf(com.fcastro.backend_kpis_management.exceptions.StoreAccessDeniedException.class);

        var handler = new com.fcastro.backend_kpis_management.exceptions.GlobalExceptionHandler();
        var store = handler.handleStoreAccessDenied(new com.fcastro.backend_kpis_management.exceptions.StoreAccessDeniedException());
        var generic = handler.handleAccessDenied(new AccessDeniedException("x"));
        assertThat(store.getStatusCode().value()).isEqualTo(403);
        assertThat(generic.getStatusCode().value()).isEqualTo(403);
        assertThat(store.getBody().getMessage()).isEqualTo("No tienes acceso a esta tienda");
        assertThat(generic.getBody().getMessage()).isNotEqualTo(store.getBody().getMessage());
    }

    @Test
    void coordinador_noVe_zonasDesactivadas() {
        zoneB.setStatus(EntityStatus.INACTIVE);
        zones.save(zoneB);
        UserDetailsImpl both = principal(Role.ZONE_COORDINATOR, null, zoneA, zoneB);
        assertThat(access.visibleStoreIds(both)).containsExactlyInAnyOrder(a1.getId(), a2.getId());
        assertThatThrownBy(() -> access.requireStore(both, b1.getId())).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void coordinadorSinZonas_noVeNada() {
        UserDetailsImpl u = principal(Role.ZONE_COORDINATOR, null);
        assertThat(access.visibleStoreIds(u)).isEmpty();
        assertThatThrownBy(() -> access.requireStore(u, a1.getId())).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void storeAdmin_ve_soloSuTienda() {
        UserDetailsImpl u = principal(Role.STORE_ADMIN, a1);
        assertThat(access.visibleStoreIds(u)).containsExactly(a1.getId());
        assertThatCode(() -> access.requireStore(u, a1.getId())).doesNotThrowAnyException();
        assertThatThrownBy(() -> access.requireStore(u, a2.getId())).isInstanceOf(AccessDeniedException.class); // misma zona
        assertThatThrownBy(() -> access.requireStore(u, b1.getId())).isInstanceOf(AccessDeniedException.class); // otra zona
    }

    @Test
    void storeAdminDeTiendaInactiva_oSinTienda_noVeNada() {
        assertThat(access.visibleStoreIds(principal(Role.STORE_ADMIN, a3Inactive))).isEmpty();
        assertThat(access.visibleStoreIds(principal(Role.STORE_ADMIN, null))).isEmpty();
    }

    @Test
    void adviser_noVeNada() {
        assertThat(access.visibleStoreIds(principal(Role.ADVISER, a1))).isEqualTo(Set.of());
    }

    @Test
    void requireWrite_exigeDataWrite_ademasDeLaTienda() {
        UserDetailsImpl manager = principal(Role.NATIONAL_MANAGER, null); // ve todas, no escribe
        assertThatCode(() -> access.requireStore(manager, a1.getId())).doesNotThrowAnyException();
        assertThatThrownBy(() -> access.requireWrite(manager, a1.getId())).isInstanceOf(AccessDeniedException.class);

        UserDetailsImpl admin = principal(Role.STORE_ADMIN, a1);
        assertThatCode(() -> access.requireWrite(admin, a1.getId())).doesNotThrowAnyException();
        assertThatThrownBy(() -> access.requireWrite(admin, b1.getId())).isInstanceOf(AccessDeniedException.class);
    }

    // ─── Resolver @CurrentStore (a través de MockMvc) ────────────────────────

    @Test
    void coordinadorSinZonas_endpoint_devuelve403() throws Exception {
        String token = login(user(Role.ZONE_COORDINATOR, null));
        mvc.perform(get("/api/test-current-store").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/test-current-store").header("Authorization", "Bearer " + token)
                        .header("X-Store-Id", a1.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    void sinHeader_unaSolaTienda_usaEsa() throws Exception {
        String token = login(user(Role.STORE_ADMIN, a1));
        mvc.perform(get("/api/test-current-store").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(content().string(a1.getId().toString()));
    }

    @Test
    void sinHeader_variasTiendas_devuelve400ConMensaje() throws Exception {
        String token = login(user(Role.ZONE_COORDINATOR, null, zoneA));
        mvc.perform(get("/api/test-current-store").header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Selecciona una tienda"))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void headerDeTiendaVisible_seUsa_yNoVisible_devuelve403() throws Exception {
        String token = login(user(Role.ZONE_COORDINATOR, null, zoneA));
        mvc.perform(get("/api/test-current-store").header("Authorization", "Bearer " + token)
                        .header("X-Store-Id", a2.getId()))
                .andExpect(status().isOk()).andExpect(content().string(a2.getId().toString()));
        mvc.perform(get("/api/test-current-store").header("Authorization", "Bearer " + token)
                        .header("X-Store-Id", b1.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    void headerNoNumerico_devuelve400() throws Exception {
        String token = login(user(Role.STORE_ADMIN, a1));
        mvc.perform(get("/api/test-current-store").header("Authorization", "Bearer " + token)
                        .header("X-Store-Id", "abc"))
                .andExpect(status().isBadRequest());
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private Zone zone(String name) {
        Zone z = new Zone();
        z.setName(name + "-" + SEQ.incrementAndGet());
        return zones.save(z);
    }

    private Store store(Zone zone, EntityStatus status) {
        int n = SEQ.incrementAndGet();
        Store s = new Store();
        s.setCode("T" + n);
        s.setName("Tienda test " + n);
        s.setZone(zone);
        s.setStatus(status);
        return stores.save(s);
    }

    private User user(Role role, Store store, Zone... userZones) {
        int n = SEQ.incrementAndGet();
        User u = new User();
        u.setUsername("u" + n);
        u.setEmail("u" + n + "@test.com");
        u.setPassword(encoder.encode(PASSWORD));
        u.setActive(true);
        u.setRole(role);
        u.setStore(store);
        u.setZones(new java.util.HashSet<>(java.util.List.of(userZones)));
        return users.saveAndFlush(u);
    }

    private UserDetailsImpl principal(Role role, Store store, Zone... userZones) {
        return UserDetailsImpl.build(user(role, store, userZones));
    }

    private String login(User u) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + u.getUsername() + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("jwt").asText();
    }
}
