package com.fcastro.backend_kpis_management.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fcastro.backend_kpis_management.model.entities.User;
import com.fcastro.backend_kpis_management.model.enums.Role;
import com.fcastro.backend_kpis_management.repositories.UserRepository;

/**
 * Fija el control de acceso de la API (fase F0 de la auditoría):
 * nada de negocio es público, NATIONAL_MANAGER solo lee, y los errores llevan su código HTTP real.
 * Spring Security trabaja con permisos (§6.2), nunca con roles.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Sql("/fixtures/tienda.sql") // los endpoints de asesores/metas/ventas exigen una tienda (T14)
class SecurityConfigurationTest {

    private static final String READER = "lector";
    private static final String PASSWORD = "lector123";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository userRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void createReadOnlyUser() {
        if (userRepository.existsByUsername(READER)) return;
        User user = new User();
        user.setUsername(READER);
        user.setEmail("lector@test.com");
        user.setPassword(passwordEncoder.encode(PASSWORD));
        user.setActive(true);
        user.setRole(Role.NATIONAL_MANAGER);
        userRepository.save(user);
    }

    // ─── Rutas públicas ──────────────────────────────────────────────────────

    @Test
    void appInfo_yHealth_sonPublicos() throws Exception {
        mvc.perform(get("/api/app/info")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void datosDeNegocio_sinToken_devuelven401() throws Exception {
        mvc.perform(get("/api/advisers")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/metrics/dashboard?year=2026&month=1&cutoffDate=2026-01-10"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/budget-template/2026/1")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/shift-templates")).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenInvalido_devuelve401_noError500() throws Exception {
        mvc.perform(get("/api/advisers").header("Authorization", "Bearer no-es-un-jwt"))
                .andExpect(status().isUnauthorized());
    }

    // ─── Login ───────────────────────────────────────────────────────────────

    @Test
    void login_conClaveIncorrecta_devuelve401ConMensaje() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"mala\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Usuario o contraseña incorrectos"));
    }

    // ─── Permisos por rol ────────────────────────────────────────────────────

    @Test
    void usuarioLector_puedeLeer_peroNoEscribir() throws Exception {
        String token = login(READER, PASSWORD);

        mvc.perform(get("/api/advisers").header("Authorization", bearer(token)))
                .andExpect(status().isOk());

        mvc.perform(put("/api/goals/1").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goal\":100,\"year\":2026,\"month\":1}"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/sales/add").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"adviserId\":1,\"amount\":100,\"saleDate\":\"2026-01-10\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/admin/users").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"otro\",\"email\":\"otro@test.com\",\"password\":\"secreto1\",\"role\":\"STORE_ADMIN\",\"storeId\":1}"))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/admin/stores").header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void login_devuelveRolYPermisos_yElJwtLosLleva() throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + READER + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("NATIONAL_MANAGER"))
                .andExpect(jsonPath("$.permissions").value(org.hamcrest.Matchers.contains(
                        "DATA_READ", "REPORTS_EXPORT", "VIEW_ALL_STORES", "STORES_VIEW")))
                .andReturn().getResponse().getContentAsString();

        String payload = json.readTree(body).get("jwt").asText().split("\\.")[1];
        JsonNode claims = json.readTree(java.util.Base64.getUrlDecoder().decode(payload));
        assertThat(claims.get("role").asText()).isEqualTo("NATIONAL_MANAGER");
        assertThat(claims.get("userId").asLong()).isEqualTo(userRepository.findByUsername(READER).orElseThrow().getId());
        assertThat(claims.get("permissions")).extracting(JsonNode::asText)
                .containsExactly("DATA_READ", "REPORTS_EXPORT", "VIEW_ALL_STORES", "STORES_VIEW");
    }


    // ─── Códigos de error ────────────────────────────────────────────────────

    @Test
    void recursoInexistente_devuelve404_noError500() throws Exception {
        String token = login(READER, PASSWORD);
        mvc.perform(get("/api/v1/budget-template/1999/1").header("Authorization", bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void asesorInexistente_devuelve404_enLecturaYEscritura() throws Exception {
        String token = login("admin", "admin123");
        mvc.perform(get("/api/advisers/999999").header("Authorization", bearer(token)))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/goals/999999").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goal\":100,\"year\":2026,\"month\":1}"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/sales/add").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"adviserId\":999999,\"amount\":100,\"saleDate\":\"2026-01-10\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void parametroFaltante_devuelve400_noError500() throws Exception {
        String token = login(READER, PASSWORD);
        mvc.perform(get("/api/metrics/dashboard").header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest());
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private String login(String username, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = json.readTree(body);
        return node.get("jwt").asText();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
