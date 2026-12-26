package com.fcastro.backend_kpis_management.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fcastro.backend_kpis_management.fixtures.BudgetWorkbook;
import com.fcastro.backend_kpis_management.exceptions.BusinessException;
import com.fcastro.backend_kpis_management.model.dto.sale.SaleRequest;
import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.model.entities.Store;
import com.fcastro.backend_kpis_management.model.entities.User;
import com.fcastro.backend_kpis_management.model.enums.AdviserStatus;
import com.fcastro.backend_kpis_management.model.enums.EntityStatus;
import com.fcastro.backend_kpis_management.model.enums.Role;
import com.fcastro.backend_kpis_management.repositories.AdviserRepository;
import com.fcastro.backend_kpis_management.repositories.AdviserSalesReportRepository;
import com.fcastro.backend_kpis_management.repositories.MonthlySummaryRepository;
import com.fcastro.backend_kpis_management.repositories.SaleRepository;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;
import com.fcastro.backend_kpis_management.repositories.UserRepository;
import com.fcastro.backend_kpis_management.services.SaleService;

/** T15: el CSV de ventas y el presupuesto se limitan a la tienda del header X-Store-Id. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Sql("/fixtures/tienda.sql")
class CsvBudgetStoreScopeTest {

    private static final String PASSWORD = "clave123";
    private static final String HEADER = "DataDGIData_NUMERO_DE_FACTURA;DataDGIData_TIPO_DE_DOCUMENTO;DataDGIData_FECHA_DE_EMISION;"
            + "DataDGIData_CODIGO_DE_SUCURSAL;DataDGIData_PUNTO_DE_FACTURACION;DataDGIData_TIPO_DE_CONTRIBUYENTE;"
            + "DataDGIData_TIPO_DE_EMISION;DataDGIData_RUC_DEL_RECEPTOR;DataDGIData_RAZON_SOCIAL_RECEPTOR;DataDGIData_SKU;"
            + "DataDGIData_QTY;DataDGIData_SUMATORIA_DE_LOS_PRECIOS_ANTES_DE_IMPUESTOS;DataDGIData_TOTAL_ITBMS;"
            + "DataDGIData_TOTAL_ISC;DataDGIData_SUMA_TOTAL_DEL_MONTO_GRAVADO;DataDGIData_VALOR_TOTAL_DE_LA_FACTURA;DataDGIData_VENDEDOR";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired StoreRepository stores;
    @Autowired UserRepository users;
    @Autowired AdviserRepository advisers;
    @Autowired AdviserSalesReportRepository reports;
    @Autowired MonthlySummaryRepository summaries;
    @Autowired SaleRepository sales;
    @Autowired SaleService saleService;
    @Autowired PasswordEncoder encoder;

    Long storeA, storeB, anaA, beaB;
    String token;

    @BeforeEach
    void data() throws Exception {
        storeA = 1L; // tienda.sql, code 036
        Store b = new Store();
        b.setCode("B1");
        b.setName("Tienda B");
        b.setZone(stores.findById(storeA).orElseThrow().getZone());
        b.setStatus(EntityStatus.ACTIVE);
        storeB = stores.save(b).getId();
        anaA = adviser("Ana", "Uno", storeA);
        beaB = adviser("Bea", "Dos", storeB);

        User u = new User();
        u.setUsername("admin15");
        u.setEmail("admin15@test.com");
        u.setPassword(encoder.encode(PASSWORD));
        u.setActive(true);
        u.setRole(Role.COMPANY_ADMIN);
        users.saveAndFlush(u);
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin15\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        token = json.readTree(body).get("jwt").asText();
    }

    @Test
    void csvDeOtraTienda_rechaza400_sinEscribir() throws Exception {
        long reportsBefore = reports.count(), summariesBefore = summaries.count(), salesBefore = sales.count();

        // El CSV trae la sucursal 036, pero se sube a la tienda B (código B1)
        mvc.perform(upload(storeB, csv("036", "BEA DOS")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("036")));

        assertThat(reports.count()).isEqualTo(reportsBefore);
        assertThat(summaries.count()).isEqualTo(summariesBefore);
        assertThat(sales.count()).isEqualTo(salesBefore);
    }

    @Test
    void csvDeLaTiendaCorrecta_seProcesa() throws Exception {
        mvc.perform(upload(storeA, csv("036", "ANA UNO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processedCount").value(1));
        assertThat(reports.findByAdviserIdAndYearAndMonth(anaA, 2026, 6)).isPresent();
    }

    @Test
    void csvUtf8ConBom_nombreConEnie_coincide() throws Exception {
        Long nuno = adviser("Nuno", "Soto", storeA);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
        out.write((HEADER + "\n" + row("036", "NUÑO SOTO") + "\n").getBytes(StandardCharsets.UTF_8));

        mvc.perform(upload(storeA, new MockMultipartFile("file", "r.csv", "text/csv", out.toByteArray())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processedCount").value(1))
                .andExpect(jsonPath("$.unmatchedVendors").isEmpty());
        assertThat(reports.findByAdviserIdAndYearAndMonth(nuno, 2026, 6)).isPresent();
    }

    @Test
    void vendedorDeOtraTienda_quedaNoEncontrado() throws Exception {
        mvc.perform(upload(storeA, csv("036", "BEA DOS")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processedCount").value(0))
                .andExpect(jsonPath("$.unmatchedVendors[0]").value("BEA DOS"));
        assertThat(reports.findByAdviserIdAndYearAndMonth(beaB, 2026, 6)).isEmpty();
    }

    @Test
    void vendedorDeAsesorDeleted_quedaNoEncontrado_yInactivoSeProcesa() throws Exception {
        Adviser ana = advisers.findById(anaA).orElseThrow();
        ana.setStatus(AdviserStatus.DELETED);
        advisers.saveAndFlush(ana);
        Long inactivo = adviser("Ines", "Tres", storeA);
        Adviser ines = advisers.findById(inactivo).orElseThrow();
        ines.setStatus(AdviserStatus.INACTIVE);
        advisers.saveAndFlush(ines);

        mvc.perform(upload(storeA, csv("036", "ANA UNO", "INES TRES")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processedCount").value(1))
                .andExpect(jsonPath("$.unmatchedVendors[0]").value("ANA UNO"))
                .andExpect(jsonPath("$.inactiveAdvisers[0]").value("Ines Tres"));
        assertThat(reports.findByAdviserIdAndYearAndMonth(anaA, 2026, 6)).isEmpty();
    }

    @Test
    void reporteCsv_esPorTienda_enVentasManualesYEnLaConsulta() throws Exception {
        mvc.perform(upload(storeA, csv("036", "ANA UNO"))).andExpect(status().isOk());

        // Mismo mes: bloquea en A, no en B
        SaleRequest enA = sale(anaA), enB = sale(beaB);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> saleService.processSale(storeA, enA))
                .isInstanceOf(BusinessException.class);
        assertThat(saleService.processSale(storeB, enB)).isNotNull();

        mvc.perform(as(get("/api/v1/adviser-sales-report?year=2026&month=6"), storeA))
                .andExpect(jsonPath("$.advisers.length()").value(1));
        mvc.perform(as(get("/api/v1/adviser-sales-report?year=2026&month=6"), storeB))
                .andExpect(jsonPath("$.advisers.length()").value(0));
    }

    @Test
    void presupuesto_esUnicoPorTienda_yLaExclusionDeAsesorAjenoDevuelve403() throws Exception {
        MockMultipartFile xlsx = BudgetWorkbook.upload(2026, 5);
        mvc.perform(as(multipart("/api/v1/budget-template/upload").file(xlsx).param("year", "2026").param("month", "5"), storeA))
                .andExpect(status().isOk());
        // Misma año/mes en otra tienda: no choca ni pisa la de A
        mvc.perform(as(multipart("/api/v1/budget-template/upload").file(xlsx).param("year", "2026").param("month", "5"), storeB))
                .andExpect(status().isOk());
        Integer idA = json.readTree(mvc.perform(as(get("/api/v1/budget-template/2026/5"), storeA)).andReturn()
                .getResponse().getContentAsString()).get("id").asInt();
        Integer idB = json.readTree(mvc.perform(as(get("/api/v1/budget-template/2026/5"), storeB)).andReturn()
                .getResponse().getContentAsString()).get("id").asInt();
        assertThat(idA).isNotEqualTo(idB);

        mvc.perform(as(post("/api/v1/budget-template/2026/5/day/2026-05-10/exclusions/" + beaB), storeA))
                .andExpect(status().isForbidden());
        mvc.perform(as(post("/api/v1/budget-template/2026/5/day/2026-05-10/exclusions/" + anaA), storeA))
                .andExpect(status().isOk());
    }

    // ─── helpers ─────────────────────────────────────────────────────────────

    private static String row(String storeCode, String vendor) {
        return String.join(";", "F1", "01", "20260610", storeCode, "001", "2", "05", "RUC", "Cliente", "444444 01/M",
                "1", "100.00", "0.00", "0.00", "0.00", "100.00", vendor);
    }

    private static MockMultipartFile csv(String storeCode, String... vendors) {
        StringBuilder sb = new StringBuilder(HEADER).append('\n');
        for (String v : vendors) sb.append(row(storeCode, v)).append('\n');
        return new MockMultipartFile("file", "r.csv", "text/csv", sb.toString().getBytes(StandardCharsets.ISO_8859_1));
    }

    private MockHttpServletRequestBuilder upload(Long storeId, MockMultipartFile file) {
        return as(multipart("/api/v1/adviser-sales-report/upload").file(file), storeId);
    }

    private SaleRequest sale(Long adviserId) {
        SaleRequest r = new SaleRequest();
        r.setAdviserId(adviserId);
        r.setSaleDate(java.time.LocalDate.of(2026, 6, 15));
        r.setAmount(10.0);
        return r;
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
