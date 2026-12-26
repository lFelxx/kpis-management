package com.fcastro.backend_kpis_management.controllers;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fcastro.backend_kpis_management.model.dto.overview.OverviewResponse;
import com.fcastro.backend_kpis_management.services.OverviewService;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;

import lombok.RequiredArgsConstructor;

/** Dashboard central (§7.2): multi-tienda, sin @CurrentStore; el alcance lo da visibleStoreIds. */
@RestController
@RequestMapping("/api/v1/overview")
@RequiredArgsConstructor
public class OverviewController {

    private final OverviewService overviewService;

    @GetMapping
    public ResponseEntity<OverviewResponse> overview(
            @AuthenticationPrincipal UserDetailsImpl user,
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate cutoffDate,
            @RequestParam(required = false) Long zoneId,
            @RequestParam(required = false) List<Long> storeIds) {
        return ResponseEntity.ok(overviewService.overview(user, year, month, cutoffDate, zoneId, storeIds));
    }

    @GetMapping("/export")
    @PreAuthorize("hasAuthority('REPORTS_EXPORT')")
    public ResponseEntity<byte[]> export(
            @AuthenticationPrincipal UserDetailsImpl user,
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate cutoffDate,
            @RequestParam(required = false) Long zoneId,
            @RequestParam(required = false) List<Long> storeIds) {
        byte[] bytes = overviewService.toExcel(overviewService.overview(user, year, month, cutoffDate, zoneId, storeIds));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        // filename* (RFC 5987), como el export de horarios
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("DASHBOARD CENTRAL %d-%02d.xlsx".formatted(year, month), StandardCharsets.UTF_8).build());
        return ResponseEntity.ok().headers(headers).body(bytes);
    }
}
