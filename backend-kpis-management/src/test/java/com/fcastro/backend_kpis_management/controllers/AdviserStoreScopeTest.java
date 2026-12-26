package com.fcastro.backend_kpis_management.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.model.entities.Store;
import com.fcastro.backend_kpis_management.model.entities.User;
import com.fcastro.backend_kpis_management.model.enums.AdviserStatus;
import com.fcastro.backend_kpis_management.model.enums.EntityStatus;
import com.fcastro.backend_kpis_management.model.enums.Role;
import com.fcastro.backend_kpis_management.repositories.AdviserRepository;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;
import com.fcastro.backend_kpis_management.repositories.UserRepository;

/** T14: asesores, metas y ventas manuales se limitan a la tienda del header X-Store-Id. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Sql("/fixtures/tienda.sql")
class AdviserStoreScopeTest {

    private static final String PASSWORD = "clave123";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired StoreRepository stores;
    @Autowired UserRepository users;
    @Autowired AdviserRepository advisers;
    @Autowired PasswordEncoder encoder;
    @Autowired com.fcastro.backend_kpis_management.repositories.GoalRepository goalRepository;

    Long storeA, storeB, anaA, beaB;
    String token;

    @BeforeEach
    void data() throws Exception {
        storeA = 1L; // tienda.sql
        Store b = new Store();
        b.setCode("B1");
        b.setName("Tienda B");
        b.setZone(stores.findById(storeA).orElseThrow().getZone());
        b.setStatus(EntityStatus.ACTIVE);
        storeB = stores.save(b).getId();
        anaA = adviser("Ana", storeA);
        beaB = adviser("Bea", storeB);

        User u = new User();
        u.setUsername("admin14");
        u.setEmail("admin14@test.com");
        u.setPassword(encoder.encode(PASSWORD));
        u.setActive(true);
        u.setRole(Role.COMPANY_ADMIN); // ve y escribe en todas las tiendas
        users.saveAndFlush(u);
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin14\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        token = json.readTree(body).get("jwt").asText();
    }

    @Test
    void asesorCreado_quedaEnLaTiendaDelHeader() throws Exception {
        String body = mvc.perform(as(post("/api/advisers"), storeB)
                        .content("{\"name\":\"Nuevo\",\"lastName\":\"Uno\",\"active\":true}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Long id = json.readTree(body).get("id").asLong();
        assertThat(advisers.findById(id).orElseThrow().getStore().getId()).isEqualTo(storeB);
    }

    @Test
    void listado_noFiltraAsesoresDeOtraTienda() throws Exception {
        mvc.perform(as(get("/api/advisers"), storeA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + anaA + ")]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.id==" + beaB + ")]").isEmpty());
    }

    @Test
    void deleted_noSeListaNiSeEdita() throws Exception {
        mvc.perform(as(delete("/api/advisers/" + anaA), storeA)).andExpect(status().isOk());
        assertThat(advisers.findById(anaA).orElseThrow().getStatus()).isEqualTo(AdviserStatus.DELETED);

        mvc.perform(as(get("/api/advisers"), storeA))
                .andExpect(jsonPath("$[?(@.id==" + anaA + ")]").isEmpty());
        mvc.perform(as(put("/api/advisers/" + anaA), storeA).content("{\"name\":\"X\",\"lastName\":\"Y\",\"active\":true}"))
                .andExpect(status().isBadRequest());
        mvc.perform(as(put("/api/goals/" + anaA), storeA).content("{\"year\":2026,\"month\":6,\"goal\":1000}"))
                .andExpect(status().isBadRequest());
        mvc.perform(as(post("/api/sales/add"), storeA).content("{\"adviserId\":" + anaA + ",\"saleDate\":\"2026-06-15\",\"amount\":10}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void metaVentaEdicionDeAsesorDeOtraTienda_devuelve403() throws Exception {
        mvc.perform(as(put("/api/goals/" + beaB), storeA).content("{\"year\":2026,\"month\":6,\"goal\":1000}"))
                .andExpect(status().isForbidden());
        mvc.perform(as(post("/api/sales/add"), storeA).content("{\"adviserId\":" + beaB + ",\"saleDate\":\"2026-06-15\",\"amount\":10}"))
                .andExpect(status().isForbidden());
        mvc.perform(as(put("/api/advisers/" + beaB), storeA).content("{\"name\":\"X\",\"lastName\":\"Y\",\"active\":true}"))
                .andExpect(status().isForbidden());
        mvc.perform(as(delete("/api/advisers/" + beaB), storeA)).andExpect(status().isForbidden());
        mvc.perform(as(get("/api/advisers/" + beaB), storeA)).andExpect(status().isForbidden());
    }

    @Test
    void metaMasiva_soloActuaEnLaTiendaActual() throws Exception {
        mvc.perform(as(put("/api/goals/all"), storeA).content("{\"year\":2026,\"month\":6,\"goal\":1000}"))
                .andExpect(status().isOk());
        assertThat(goals(anaA)).isEqualTo(1);
        assertThat(goals(beaB)).isZero();
    }

    private long goals(Long adviserId) {
        return goalRepository.findByAdviserIdAndYearAndMonth(adviserId, 2026, 6).stream().count();
    }

    private Long adviser(String name, Long storeId) {
        Adviser a = new Adviser();
        a.setName(name);
        a.setLastname("Test");
        a.setStore(stores.findById(storeId).orElseThrow());
        return advisers.saveAndFlush(a).getId();
    }

    private MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder b, Long storeId) {
        return b.header("Authorization", "Bearer " + token).header("X-Store-Id", storeId)
                .contentType(MediaType.APPLICATION_JSON);
    }
}
