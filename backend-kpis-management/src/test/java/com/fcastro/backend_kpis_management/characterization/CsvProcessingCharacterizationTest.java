package com.fcastro.backend_kpis_management.characterization;

import com.fcastro.backend_kpis_management.model.dto.salesReport.SalesReportPageResponse;
import com.fcastro.backend_kpis_management.model.entities.MonthlySummary;
import com.fcastro.backend_kpis_management.model.entities.Sale;
import com.fcastro.backend_kpis_management.repositories.AdviserRepository;
import com.fcastro.backend_kpis_management.repositories.MonthlySummaryRepository;
import com.fcastro.backend_kpis_management.repositories.SaleRepository;
import com.fcastro.backend_kpis_management.services.AdviserSalesReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

class CsvProcessingCharacterizationTest extends CharacterizationTestBase {

    private static final String HEADER = "DataDGIData_NUMERO_DE_FACTURA;DataDGIData_TIPO_DE_DOCUMENTO;DataDGIData_FECHA_DE_EMISION;"
            + "DataDGIData_CODIGO_DE_SUCURSAL;DataDGIData_PUNTO_DE_FACTURACION;DataDGIData_TIPO_DE_CONTRIBUYENTE;"
            + "DataDGIData_TIPO_DE_EMISION;DataDGIData_RUC_DEL_RECEPTOR;DataDGIData_RAZON_SOCIAL_RECEPTOR;DataDGIData_SKU;"
            + "DataDGIData_QTY;DataDGIData_SUMATORIA_DE_LOS_PRECIOS_ANTES_DE_IMPUESTOS;DataDGIData_TOTAL_ITBMS;"
            + "DataDGIData_TOTAL_ISC;DataDGIData_SUMA_TOTAL_DEL_MONTO_GRAVADO;DataDGIData_VALOR_TOTAL_DE_LA_FACTURA;DataDGIData_VENDEDOR";

    /** factura;tipo;fecha;sku;qty;neto;bruto;vendedor */
    private static String row(String inv, String type, String date, String sku, int qty, String net, String gross, String vendor) {
        return String.join(";", inv, type, date, "036", "001", "2", "05", "RUC", "Cliente", sku, String.valueOf(qty), net, "0.00", "0.00", "0.00", gross, vendor);
    }

    private static final String CSV = String.join("\n", HEADER,
            // semana 46 (9-15 nov)
            row("F001", "01", "20261109", "111111 01/M", 2, "200.00", "238.00", "ASESOR01 TEST"),
            row("F001", "01", "20261109", "222222 05/L", 1, "100.00", "119.00", "ASESOR01 TEST"),
            row("F002", "01", "20261111", "111111 01/S", 1, "100.00", "119.00", "ASESOR01 TEST"),
            row("F003", "01", "20261110", "333333 02/M", 3, "300.00", "357.00", "ASESOR02 TEST"),
            row("F004", "01", "20261112", "111111 01/M", 1, "150.00", "178.50", "ASESOR03 TEST"),
            // semana 47 (16-19 nov), incluye nota crédito
            row("F005", "01", "20261116", "111111 01/M", 2, "400.00", "476.00", "ASESOR01 TEST"),
            row("NC01", "04", "20261117", "111111 01/M", 1, "-100.00", "-119.00", "ASESOR01 TEST"),
            row("F006", "01", "20261117", "333333 02/M", 2, "250.00", "297.50", "ASESOR02 TEST"),
            row("F007", "01", "20261118", "222222 05/L", 1, "120.00", "142.80", "ASESOR03 TEST"),
            row("F008", "01", "20261118", "222222 05/L", 1, "90.00", "107.10", "VENDEDOR DESCONOCIDO"),
            // semana 48 (23-25 nov): es la última, la que expone el WoW del reporte
            row("F009", "01", "20261123", "111111 01/M", 1, "180.00", "214.20", "ASESOR01 TEST"),
            row("F010", "01", "20261124", "333333 02/M", 2, "260.00", "309.40", "ASESOR02 TEST"),
            row("F011", "01", "20261125", "222222 05/L", 1, "75.00", "89.25", "ASESOR03 TEST")
    ) + "\n";

    @Autowired AdviserSalesReportService service;
    @Autowired MonthlySummaryRepository monthlySummaryRepository;
    @Autowired SaleRepository saleRepository;
    @Autowired AdviserRepository adviserRepository;

    @Test
    void procesa_csv_sintetico_nov_2026() throws Exception {
        var file = new MockMultipartFile("file", "ventas.csv", "text/csv", CSV.getBytes(StandardCharsets.ISO_8859_1));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("upload", service.processCsvReport(1L, file));

        Map<Long, Double> totals = new TreeMap<>();
        Map<Long, List<String>> salesByDay = new TreeMap<>();
        for (long id : new long[]{1L, 2L, 3L}) {
            MonthlySummary ms = monthlySummaryRepository.findByAdviserIdAndYearAndMonth(id, 2026, 11).orElseThrow();
            totals.put(id, ms.getTotalSales());
            var adviser = adviserRepository.findById(id).orElseThrow();
            List<String> days = new ArrayList<>();
            saleRepository.findByAdviserAndSaleDateBetween(adviser, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)).stream()
                    .sorted(Comparator.comparing(Sale::getSaleDate))
                    .forEach(s -> days.add(s.getSaleDate() + "=" + s.getAmount()));
            salesByDay.put(id, days);
        }
        out.put("monthlySummaryTotalSales", totals);
        out.put("salesByDay", salesByDay);

        SalesReportPageResponse page = service.getByYearAndMonth(1L, 2026, 11);
        out.put("reportByAdviser", page.advisers().stream()
                .sorted(Comparator.comparing(a -> a.getAdviserId()))
                .toList());
        out.put("reportSummary", page.summary());
        Snapshot.assertMatches("csv_processing_2026_11", out);
    }
}
