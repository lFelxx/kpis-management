package com.fcastro.backend_kpis_management.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fcastro.backend_kpis_management.config.JwtAuthenticationFilter;
import com.fcastro.backend_kpis_management.repositories.UserRepository;

/** Mi perfil: cambio de contraseña propia y bloqueo mientras la contraseña sea temporal. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Sql("/fixtures/tienda.sql")
class AccountPasswordTest {

    private static final String TEMP = "temporal1";
    private static final String NEW = "Nueva-Clave-2026";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;

    @Test
    void usuarioCreadoPorAdmin_debeCambiarLaTemporal_yLuegoUsaLaApp() throws Exception {
        String admin = token(login("admin", "admin123"));
        call(post("/api/admin/users"), admin,
                "{\"username\":\"gerente1\",\"email\":\"gerente1@test.com\",\"password\":\"" + TEMP
                        + "\",\"role\":\"NATIONAL_MANAGER\"}")
                .andExpect(status().isCreated());

        JsonNode first = login("gerente1", TEMP);
        assertThat(first.get("mustChangePassword").asBoolean()).isTrue();
        String t = token(first);

        // Bloqueado fuera del perfil, con el mensaje que reconoce el frontend
        call(get("/api/stores"), t, null).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(JwtAuthenticationFilter.PASSWORD_CHANGE_REQUIRED));
        call(get("/api/me"), t, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.mustChangePassword").value(true));

        // Solo lectura (sin DATA_WRITE) y aun así puede cambiar su contraseña
        call(put("/api/me/password"), t, body("mala", NEW)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La contraseña actual no es correcta"));
        call(put("/api/me/password"), t, body(TEMP, "corta1A")).andExpect(status().isBadRequest());
        call(put("/api/me/password"), t, body(TEMP, "xxGerente1xxYY")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("nombre de usuario")));
        call(put("/api/me/password"), t, body(TEMP, NEW)).andExpect(status().isNoContent());

        assertThat(users.findByUsername("gerente1").orElseThrow().getMustChangePassword()).isFalse();
        call(get("/api/stores"), t, null).andExpect(status().isOk());

        JsonNode again = login("gerente1", NEW);
        assertThat(again.get("mustChangePassword").asBoolean()).isFalse();
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"gerente1\",\"password\":\"" + TEMP + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void resetPorAdmin_vuelveAExigirCambio() throws Exception {
        String admin = token(login("admin", "admin123"));
        long id = json.readTree(call(post("/api/admin/users"), admin,
                "{\"username\":\"gerente2\",\"email\":\"gerente2@test.com\",\"password\":\"" + TEMP
                        + "\",\"role\":\"NATIONAL_MANAGER\"}").andReturn().getResponse().getContentAsString()).get("id").asLong();
        call(put("/api/me/password"), token(login("gerente2", TEMP)), body(TEMP, NEW)).andExpect(status().isNoContent());

        String temp = json.readTree(call(post("/api/admin/users/" + id + "/reset-password"), admin, null)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("temporaryPassword").asText();
        assertThat(login("gerente2", temp).get("mustChangePassword").asBoolean()).isTrue();
    }

    @Test
    void me_incluyeZonasACargo() throws Exception {
        String admin = token(login("admin", "admin123"));
        createUser(admin, "tienda1", "STORE_ADMIN", ",\"storeId\":1");
        createUser(admin, "coord1", "ZONE_COORDINATOR", ",\"zoneIds\":[1]");
        createUser(admin, "gerente3", "NATIONAL_MANAGER", "");

        call(get("/api/me"), token(login("tienda1", TEMP)), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.zoneNames[0]").value("Central"));
        call(get("/api/me"), token(login("coord1", TEMP)), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.zoneNames[0]").value("Central"));
        call(get("/api/me"), token(login("gerente3", TEMP)), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.zoneNames").isEmpty());
    }

    private void createUser(String adminToken, String username, String role, String extra) throws Exception {
        call(post("/api/admin/users"), adminToken, "{\"username\":\"" + username + "\",\"email\":\"" + username
                + "@test.com\",\"password\":\"" + TEMP + "\",\"role\":\"" + role + "\"" + extra + "}")
                .andExpect(status().isCreated());
    }

    @Test
    void sinToken_401() throws Exception {
        mvc.perform(put("/api/me/password").contentType(MediaType.APPLICATION_JSON).content(body(TEMP, NEW)))
                .andExpect(status().isUnauthorized());
    }

    private String body(String current, String next) {
        return "{\"currentPassword\":\"" + current + "\",\"newPassword\":\"" + next + "\"}";
    }

    private ResultActions call(MockHttpServletRequestBuilder b, String token, String content) throws Exception {
        b.header("Authorization", "Bearer " + token);
        if (content != null) b.contentType(MediaType.APPLICATION_JSON).content(content);
        return mvc.perform(b);
    }

    private JsonNode login(String username, String password) throws Exception {
        return json.readTree(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private String token(JsonNode loginBody) {
        return loginBody.get("jwt").asText();
    }
}
