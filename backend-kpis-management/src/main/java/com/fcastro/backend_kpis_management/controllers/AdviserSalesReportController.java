package com.fcastro.backend_kpis_management.controllers;

import com.fcastro.backend_kpis_management.model.dto.salesReport.CsvUploadResponse;
import com.fcastro.backend_kpis_management.model.dto.salesReport.SalesReportPageResponse;
import com.fcastro.backend_kpis_management.services.AdviserSalesReportService;
import com.fcastro.backend_kpis_management.security.CurrentStore;
import com.fcastro.backend_kpis_management.security.StoreAccessService;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/adviser-sales-report")
@RequiredArgsConstructor
@Slf4j
public class AdviserSalesReportController {

    private final AdviserSalesReportService adviserSalesReportService;
    private final StoreAccessService storeAccess;

    @PostMapping("/upload")
    public ResponseEntity<CsvUploadResponse> uploadCsvReport(
            @AuthenticationPrincipal UserDetailsImpl user, @CurrentStore Long storeId,
            @RequestParam("file") MultipartFile file) {
        storeAccess.requireWrite(user, storeId);
        log.info("Recibiendo reporte CSV: {}", file.getOriginalFilename());
        return ResponseEntity.ok(adviserSalesReportService.processCsvReport(storeId, file));
    }

    @GetMapping
    public ResponseEntity<SalesReportPageResponse> getByPeriod(
            @CurrentStore Long storeId,
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(adviserSalesReportService.getByYearAndMonth(storeId, year, month));
    }
}
