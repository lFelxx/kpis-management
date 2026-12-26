package com.fcastro.backend_kpis_management.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fcastro.backend_kpis_management.client.MlServiceClient;
import com.fcastro.backend_kpis_management.model.dto.prediction.StoreClosingRequest;
import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.model.entities.Store;
import com.fcastro.backend_kpis_management.model.entities.User;
import com.fcastro.backend_kpis_management.model.enums.AdviserStatus;
import com.fcastro.backend_kpis_management.model.enums.EntityStatus;
import com.fcastro.backend_kpis_management.model.enums.Role;
import com.fcastro.backend_kpis_management.repositories.AdviserRepository;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;
import com.fcastro.backend_kpis_management.repositories.UserRepository;

/** T17: predicciones e insights acotados por tienda. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Sql("/fixtures/tienda.sql")
class PredictionStoreScopeTest {

    private static final String PASSWORD = "clave123";
    private static final String PERIOD = "?year=2026&month=5";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired StoreRepository stores;
    @Autowired UserRepository users;
    @Autowired AdviserRepository advisers;
    @Autowired PasswordEncoder encoder;
    @MockitoBean MlServiceClient ml;

    Long storeA, storeB, anaA, beaB, deletedA;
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
        deletedA = adviser("Del", "Tres", storeA);
        advisers.findById(deletedA).orElseThrow().setStatus(AdviserStatus.DELETED);
        advisers.flush();

        User u = new User();
        u.setUsername("admin17");
        u.setEmail("admin17@test.com");
        u.setPassword(encoder.encode(PASSWORD));
        u.setActive(true);
        u.setRole(Role.COMPANY_ADMIN);
        users.saveAndFlush(u);
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin17\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        token = json.readTree(body).get("jwt").asText();
    }

    @Test
    void asesorDeOtraTienda_da403_enCadaEndpointPorAsesor() throws Exception {
        for (String path : new String[] {"closing", "risk", "anomalies", "insights"}) {
            mvc.perform(as(get("/api/predictions/" + path + "/" + anaA + PERIOD), storeB))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(as(get("/api/predictions/patterns/" + anaA), storeB)).andExpect(status().isForbidden());
    }

    @Test
    void asesorInexistenteOEliminado_da404() throws Exception {
        for (Long id : new Long[] {999999L, deletedA}) {
            mvc.perform(as(get("/api/predictions/closing/" + id + PERIOD), storeA)).andExpect(status().isNotFound());
            mvc.perform(as(get("/api/predictions/patterns/" + id), storeA)).andExpect(status().isNotFound());
        }
    }

    @Test
    void storeClosing_sumaSoloLosAsesoresDeLaTienda() throws Exception {
        mvc.perform(as(get("/api/predictions/store-closing" + PERIOD), storeB)).andExpect(status().isOk());
        var captor = ArgumentCaptor.forClass(StoreClosingRequest.class);
        verify(ml).predictStoreClosing(captor.capture());
        assertThat(captor.getValue().advisers()).extracting("adviserId").containsExactly(beaB);
    }

    private Long adviser(String name, String lastname, Long storeId) {
        Adviser a = new Adviser();
        a.setName(name);
        a.setLastname(lastname);
        a.setStore(stores.findById(storeId).orElseThrow());
        return advisers.saveAndFlush(a).getId();
    }

    private MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder b, Long storeId) {
        return b.header("Authorization", "Bearer " + token).header("X-Store-Id", storeId);
    }
}
