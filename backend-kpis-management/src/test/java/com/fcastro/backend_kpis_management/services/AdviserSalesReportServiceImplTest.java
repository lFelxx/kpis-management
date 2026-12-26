package com.fcastro.backend_kpis_management.services;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import com.fcastro.backend_kpis_management.model.dto.metrics.BestAdviserInfo;
import com.fcastro.backend_kpis_management.model.dto.metrics.DashboardMetricsResponse;
import com.fcastro.backend_kpis_management.model.dto.salesReport.CsvUploadResponse;
import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.model.entities.AdviserSalesReport;
import com.fcastro.backend_kpis_management.model.entities.MonthlySummary;
import com.fcastro.backend_kpis_management.model.enums.AdviserStatus;
import com.fcastro.backend_kpis_management.model.enums.TeamRole;
import com.fcastro.backend_kpis_management.repositories.AdviserRepository;
import com.fcastro.backend_kpis_management.repositories.AdviserSalesReportRepository;
import com.fcastro.backend_kpis_management.repositories.MonthlySummaryRepository;
import com.fcastro.backend_kpis_management.repositories.SaleRepository;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;

/**
 * Las notas crédito (TIPO_DE_DOCUMENTO = 04) son devoluciones: restan unidades,
 * no cuentan como factura y no inflan el producto estrella.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Sql("/fixtures/tienda.sql")
class AdviserSalesReportServiceImplTest {

    @Autowired AdviserSalesReportService service;
    @Autowired AdviserRepository adviserRepository;
    @Autowired AdviserSalesReportRepository reportRepository;
    @Autowired MonthlySummaryRepository monthlySummaryRepository;
    @Autowired SaleRepository saleRepository;
    @Autowired MetricsService metricsService;
    @Autowired StoreRepository storeRepository;

    private Adviser carlos;
    private Adviser luisa;

    @BeforeEach
    void setUp() throws Exception {
        carlos = adviser("Carlos", "Peña");
        luisa = adviser("Luisa", "Gomez");
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("sales_report_returns_test.csv")) {
            service.processCsvReport(1L, new MockMultipartFile("file", "report.csv", "text/csv", is));
        }
    }

    @Test
    void devolucion_restaUnidades_yNoCuentaComoFactura() {
        AdviserSalesReport report = reportOf(carlos);
        assertThat(report.getInvoiceCount()).isEqualTo(2);
        assertThat(report.getUnitsSold()).isEqualTo(3);
        assertThat(report.getUpt()).isEqualTo(1.5);
        assertThat(report.getNetSales()).isEqualTo(300.0);
        assertThat(report.getGrossSales()).isEqualTo(357.0);
    }

    @Test
    void productoEstrella_cuentaUnidadesNetasDeDevoluciones() {
        AdviserSalesReport report = reportOf(carlos);
        assertThat(report.getStarProductSku()).isEqualTo("111111 01");
        assertThat(report.getStarProductQty()).isEqualTo(2);
    }

    @Test
    void asesorConSoloDevoluciones_noRompeElCalculo() {
        AdviserSalesReport report = reportOf(luisa);
        assertThat(report.getInvoiceCount()).isZero();
        assertThat(report.getUnitsSold()).isEqualTo(-1);
        assertThat(report.getUpt()).isZero();
        assertThat(report.getNetSales()).isEqualTo(-50.0);
        assertThat(report.getStarProductSku()).isNull();
    }

    /** Un mes con reporte pero sin comparación semanal (p. ej. datos cargados sin CSV) no debe dar 500. */
    @Test
    void resumen_sinComparacionSemanal_noFalla_yCrecimientoEsNull() {
        AdviserSalesReport report = new AdviserSalesReport();
        report.setAdviser(carlos);
        report.setYear(2026);
        report.setMonth(12);
        report.setInvoiceCount(4);
        report.setUnitsSold(6);
        report.setUpt(1.5);
        report.setGrossSales(400.0);
        report.setNetSales(336.0);
        reportRepository.save(report);

        var summary = service.getByYearAndMonth(1L, 2026, 12).summary();

        assertThat(summary.totalInvoices()).isEqualTo(4);
        assertThat(summary.storeWowGrowthPercentage()).isNull();
    }

    // ─── Vendedores que hoy no son asesores activos (B5, B6, §10.2) ─────────

    private static final String HEADER = "DataDGIData_NUMERO_DE_FACTURA;DataDGIData_TIPO_DE_DOCUMENTO;DataDGIData_FECHA_DE_EMISION;"
            + "DataDGIData_CODIGO_DE_SUCURSAL;DataDGIData_PUNTO_DE_FACTURACION;DataDGIData_TIPO_DE_CONTRIBUYENTE;"
            + "DataDGIData_TIPO_DE_EMISION;DataDGIData_RUC_DEL_RECEPTOR;DataDGIData_RAZON_SOCIAL_RECEPTOR;DataDGIData_SKU;"
            + "DataDGIData_QTY;DataDGIData_SUMATORIA_DE_LOS_PRECIOS_ANTES_DE_IMPUESTOS;DataDGIData_TOTAL_ITBMS;"
            + "DataDGIData_TOTAL_ISC;DataDGIData_SUMA_TOTAL_DEL_MONTO_GRAVADO;DataDGIData_VALOR_TOTAL_DE_LA_FACTURA;DataDGIData_VENDEDOR";

    private static String row(String inv, String date, int qty, String net, String vendor) {
        return String.join(";", inv, "01", date, "036", "001", "2", "05", "RUC", "Cliente", "444444 01/M",
                String.valueOf(qty), net, "0.00", "0.00", "0.00", net, vendor);
    }

    private CsvUploadResponse upload(String... rows) {
        String csv = HEADER + "\n" + String.join("\n", rows) + "\n";
        return service.processCsvReport(1L, new MockMultipartFile("file", "r.csv", "text/csv", csv.getBytes(StandardCharsets.ISO_8859_1)));
    }

    @Test
    void asesorInactivoEnCsv_seProcesaYSeAvisa() {
        Adviser pedro = adviser("Pedro", "Soto");
        pedro.setStatus(AdviserStatus.INACTIVE);
        adviserRepository.save(pedro);

        CsvUploadResponse res = upload(
                row("F900", "20260610", 1, "100.00", "PEDRO SOTO"),
                row("F901", "20260610", 1, "70.00", "NADIE CONOCIDO"));

        assertThat(res.getInactiveAdvisers()).containsExactly("Pedro Soto");
        assertThat(res.getUnmatchedVendors()).containsExactly("NADIE CONOCIDO");
        assertThat(res.getProcessedCount()).isEqualTo(1);
        assertThat(summaryOf(pedro).getTotalSales()).isEqualTo(100.0);
        assertThat(saleRepository.findByAdviserAndSaleDateBetween(pedro, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30))).hasSize(1);
        // Tienda: Carlos 300 + Luisa -50 + Pedro (inactivo) 100
        assertThat(dashboardJune().totalSales()).isEqualTo(350.0);
    }

    @Test
    void auxiliarConVentasPasadas_cuentaEnTotalPeroNoEnRanking() {
        Adviser ana = adviser("Ana", "Aux");
        ana.setTeamRole(TeamRole.AUXILIARY);
        ana.setUpt(9.0);
        adviserRepository.save(ana);

        CsvUploadResponse res = upload(row("F950", "20260611", 2, "1000.00", "ANA AUX"));

        assertThat(res.getProcessedCount()).isEqualTo(1);
        assertThat(res.getUnmatchedVendors()).isEmpty();
        assertThat(res.getInactiveAdvisers()).isEmpty();
        assertThat(summaryOf(ana).getTotalSales()).isEqualTo(1000.0);
        assertThat(saleRepository.findByAdviserAndSaleDateBetween(ana, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30))).hasSize(1);

        DashboardMetricsResponse d = dashboardJune();
        assertThat(d.totalSales()).isEqualTo(1250.0);
        assertThat(d.averageSales()).isEqualTo(125.0); // (300 - 50) / 2 asesores activos que venden
        assertThat(Arrays.asList(d.bestAdviser(), d.bestUptAdviser(), d.worstAdviser()))
                .filteredOn(i -> i != null)
                .extracting(BestAdviserInfo::adviserId)
                .doesNotContain(ana.getId());
    }

    private DashboardMetricsResponse dashboardJune() {
        return metricsService.getDashboardMetrics(1L, 2026, 6, LocalDate.of(2026, 6, 30));
    }

    private MonthlySummary summaryOf(Adviser adviser) {
        return monthlySummaryRepository.findByAdviserIdAndYearAndMonth(adviser.getId(), 2026, 6).orElseThrow();
    }

    private Adviser adviser(String name, String lastname) {
        Adviser a = new Adviser();
        a.setName(name);
        a.setLastname(lastname);
        a.setStore(storeRepository.findFirstByOrderByIdAsc().orElseThrow());
        return adviserRepository.save(a);
    }

    private AdviserSalesReport reportOf(Adviser adviser) {
        return reportRepository.findByAdviserIdAndYearAndMonth(adviser.getId(), 2026, 6).orElseThrow();
    }
}
