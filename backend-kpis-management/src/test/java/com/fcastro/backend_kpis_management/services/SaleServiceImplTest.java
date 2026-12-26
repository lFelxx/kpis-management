package com.fcastro.backend_kpis_management.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import com.fcastro.backend_kpis_management.exceptions.BusinessException;
import com.fcastro.backend_kpis_management.model.dto.sale.SaleRequest;
import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.model.entities.AdviserSalesReport;
import com.fcastro.backend_kpis_management.repositories.AdviserRepository;
import com.fcastro.backend_kpis_management.repositories.AdviserSalesReportRepository;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;

/** B3: en un mes con reporte CSV la venta manual se perdería al re-subir, así que se rechaza (400 vía GlobalExceptionHandler). */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Sql("/fixtures/tienda.sql")
class SaleServiceImplTest {

    @Autowired SaleService saleService;
    @Autowired AdviserRepository adviserRepository;
    @Autowired AdviserSalesReportRepository reportRepository;
    @Autowired StoreRepository storeRepository;

    private Adviser adviser;

    @BeforeEach
    void setUp() {
        adviser = new Adviser();
        adviser.setName("Ana");
        adviser.setLastname("Venta");
        adviser.setStore(storeRepository.findFirstByOrderByIdAsc().orElseThrow());
        adviser = adviserRepository.save(adviser);

        AdviserSalesReport report = new AdviserSalesReport();
        report.setAdviser(adviser);
        report.setYear(2026);
        report.setMonth(6);
        report.setUpt(1.0);
        report.setGrossSales(0.0);
        report.setNetSales(0.0);
        reportRepository.save(report);
    }

    @Test
    void ventaManual_enMesConCsv_devuelve400() {
        assertThatThrownBy(() -> saleService.processSale(1L, request(LocalDate.of(2026, 6, 15))))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Este mes ya tiene reporte CSV; las ventas se cargan desde el archivo");
    }

    @Test
    void ventaManual_enMesSinCsv_seRegistra() {
        assertThat(saleService.processSale(1L, request(LocalDate.of(2026, 7, 15)))).isNotNull();
    }

    private SaleRequest request(LocalDate date) {
        SaleRequest r = new SaleRequest();
        r.setAdviserId(adviser.getId());
        r.setSaleDate(date);
        r.setAmount(1000.0);
        return r;
    }
}
