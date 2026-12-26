package com.fcastro.backend_kpis_management.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.model.entities.Store;
import com.fcastro.backend_kpis_management.model.entities.User;
import com.fcastro.backend_kpis_management.model.enums.EntityStatus;
import com.fcastro.backend_kpis_management.model.enums.Role;
import com.fcastro.backend_kpis_management.repositories.AdviserRepository;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;
import com.fcastro.backend_kpis_management.repositories.UserRepository;

/** T18: horarios, turnos, reglas, configuración y exportación por tienda. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Sql("/fixtures/tienda.sql")
class ScheduleStoreScopeTest {

    private static final String PASSWORD = "clave123";
    private static final String WEEK = "2026-10-19";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired StoreRepository stores;
    @Autowired UserRepository users;
    @Autowired AdviserRepository advisers;
    @Autowired PasswordEncoder encoder;

    Long storeA, storeB, anaA, beaB;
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

        User u = new User();
        u.setUsername("admin18");
        u.setEmail("admin18@test.com");
        u.setPassword(encoder.encode(PASSWORD));
        u.setActive(true);
        u.setRole(Role.COMPANY_ADMIN);
        users.saveAndFlush(u);
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin18\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        token = json.readTree(body).get("jwt").asText();
    }

    @Test
    void lamismaSemanaSePuedeCrearEnDosTiendas_yCadaUnaVeSoloLoSuyo() throws Exception {
        JsonNode a = createSchedule(storeA);
        JsonNode b = createSchedule(storeB);

        assertThat(a.get("slots")).hasSize(7);
        assertThat(a.get("slots").get(0).get("adviserId").asLong()).isEqualTo(anaA);
        assertThat(b.get("slots").get(0).get("adviserId").asLong()).isEqualTo(beaB);
        JsonNode listB = body(mvc.perform(as(get("/api/v1/schedule"), storeB)).andExpect(status().isOk()));
        assertThat(listB).hasSize(1);
        assertThat(listB.get(0).get("id").asLong()).isEqualTo(b.get("id").asLong());
    }

    @Test
    void horarioDeOtraTienda_da403_enTodosLosEndpoints() throws Exception {
        JsonNode a = createSchedule(storeA);
        long id = a.get("id").asLong();
        long slotId = a.get("slots").get(0).get("id").asLong();

        forbidden(get("/api/v1/schedule/" + id));
        forbidden(post("/api/v1/schedule/" + id + "/generate"));
        forbidden(put("/api/v1/schedule/" + id + "/publish"));
        forbidden(put("/api/v1/schedule/" + id + "/unpublish"));
        forbidden(delete("/api/v1/schedule/" + id + "/slots"));
        forbidden(get("/api/v1/schedule/" + id + "/export"));
        forbidden(put("/api/v1/schedule/slots/" + slotId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"isRestDay\":true}"));
    }

    @Test
    void reordenarEquipo_conAsesorDeOtraTienda_da403() throws Exception {
        mvc.perform(as(put("/api/v1/schedule/team-order").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"adviserIds\":[" + anaA + "]}"), storeB))
                .andExpect(status().isForbidden());
        mvc.perform(as(put("/api/v1/schedule/team-order").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"adviserIds\":[" + anaA + "]}"), storeA))
                .andExpect(status().isNoContent());
    }

    @Test
    void turnos_sonPorTienda() throws Exception {
        long tplA = createTemplate(storeA, "Apertura A");

        assertThat(body(mvc.perform(as(get("/api/v1/shift-templates"), storeA)).andExpect(status().isOk()))).hasSize(1);
        assertThat(body(mvc.perform(as(get("/api/v1/shift-templates"), storeB)).andExpect(status().isOk()))).isEmpty();
        mvc.perform(as(put("/api/v1/shift-templates/" + tplA).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"x\"}"), storeB)).andExpect(status().isForbidden());
        mvc.perform(as(delete("/api/v1/shift-templates/" + tplA), storeB)).andExpect(status().isForbidden());
    }

    @Test
    void slotConTurnoDeOtraTienda_da403() throws Exception {
        long tplB = createTemplate(storeB, "Cierre B");
        JsonNode a = createSchedule(storeA);
        long slotId = a.get("slots").get(0).get("id").asLong();

        mvc.perform(as(put("/api/v1/schedule/slots/" + slotId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"shiftTemplateId\":" + tplB + "}"), storeA)).andExpect(status().isForbidden());
    }

    @Test
    void configuracion_esPorTienda() throws Exception {
        mvc.perform(as(put("/api/v1/schedule/config").contentType(MediaType.APPLICATION_JSON)
                .content("{\"lunchMinutes\":30}"), storeA)).andExpect(status().isOk());

        assertThat(config(storeA).get("lunchMinutes").asInt()).isEqualTo(30);
        assertThat(config(storeB).get("lunchMinutes").asInt()).isEqualTo(60);

        mvc.perform(as(put("/api/v1/schedule/config").contentType(MediaType.APPLICATION_JSON)
                .content("{\"lunchMinutes\":45}"), storeB)).andExpect(status().isOk());
        assertThat(config(storeA).get("lunchMinutes").asInt()).isEqualTo(30);
        assertThat(config(storeB).get("lunchMinutes").asInt()).isEqualTo(45);
    }

    @Test
    void reglasDeGeneracion_sonPorTienda() throws Exception {
        long tplA = createTemplate(storeA, "Apertura A");
        JsonNode rule = body(mvc.perform(as(post("/api/v1/generation-rules").contentType(MediaType.APPLICATION_JSON)
                .content("{\"shiftTemplateId\":" + tplA + "}"), storeA)).andExpect(status().isCreated()));
        long ruleId = rule.get("id").asLong();

        assertThat(body(mvc.perform(as(get("/api/v1/generation-rules"), storeA)).andExpect(status().isOk()))).hasSize(1);
        assertThat(body(mvc.perform(as(get("/api/v1/generation-rules"), storeB)).andExpect(status().isOk()))).isEmpty();
        mvc.perform(as(post("/api/v1/generation-rules").contentType(MediaType.APPLICATION_JSON)
                .content("{\"shiftTemplateId\":" + tplA + "}"), storeB)).andExpect(status().isForbidden());
        mvc.perform(as(put("/api/v1/generation-rules/" + ruleId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"advisersPerDay\":3}"), storeB)).andExpect(status().isForbidden());
        mvc.perform(as(delete("/api/v1/generation-rules/" + ruleId), storeB)).andExpect(status().isForbidden());
    }

    @Test
    void exportar_llevaElNombreDeLaTiendaDeLaBd_yElArchivoSeNombraConEllaYLaSemana() throws Exception {
        long idA = createSchedule(storeA).get("id").asLong();
        long idB = createSchedule(storeB).get("id").asLong();

        var resA = mvc.perform(as(get("/api/v1/schedule/" + idA + "/export"), storeA))
                .andExpect(status().isOk()).andReturn().getResponse();
        var resB = mvc.perform(as(get("/api/v1/schedule/" + idB + "/export"), storeB))
                .andExpect(status().isOk()).andReturn().getResponse();

        assertThat(headerName(resA.getHeader(HttpHeaders.CONTENT_DISPOSITION)))
                .isEqualTo("HORARIO SEMANAL LA ESTACIÓN " + WEEK + ".xlsx");
        assertThat(headerName(resB.getHeader(HttpHeaders.CONTENT_DISPOSITION)))
                .isEqualTo("HORARIO SEMANAL TIENDA B " + WEEK + ".xlsx");
        assertThat(storeCell(resA.getContentAsByteArray())).isEqualTo("TIENDA : LA ESTACIÓN");
        assertThat(storeCell(resB.getContentAsByteArray())).isEqualTo("TIENDA : TIENDA B");
    }

    // ─── helpers ─────────────────────────────────────────────────────────────

    private static String headerName(String contentDisposition) {
        return ContentDisposition.parse(contentDisposition).getFilename();
    }

    private static String storeCell(byte[] xlsx) throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(xlsx))) {
            return wb.getSheetAt(0).getRow(1).getCell(0).getStringCellValue();
        }
    }

    private void forbidden(MockHttpServletRequestBuilder b) throws Exception {
        mvc.perform(as(b, storeB)).andExpect(status().isForbidden());
    }

    private JsonNode createSchedule(Long storeId) throws Exception {
        return body(mvc.perform(as(post("/api/v1/schedule").param("weekStart", WEEK), storeId))
                .andExpect(status().isCreated()));
    }

    private long createTemplate(Long storeId, String name) throws Exception {
        return body(mvc.perform(as(post("/api/v1/shift-templates").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"startTime\":\"09:50\",\"endTime\":\"17:00\"}"), storeId))
                .andExpect(status().isCreated())).get("id").asLong();
    }

    private JsonNode config(Long storeId) throws Exception {
        return body(mvc.perform(as(get("/api/v1/schedule/config"), storeId)).andExpect(status().isOk()));
    }

    private JsonNode body(org.springframework.test.web.servlet.ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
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
