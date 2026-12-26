package com.fcastro.backend_kpis_management.controllers;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fcastro.backend_kpis_management.model.dto.adviser.AdviserRequest;
import com.fcastro.backend_kpis_management.model.dto.adviser.AdviserResponse;
import com.fcastro.backend_kpis_management.services.AdviserService;

import com.fcastro.backend_kpis_management.security.CurrentStore;
import com.fcastro.backend_kpis_management.security.StoreAccessService;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequiredArgsConstructor
@RestController
@RequestMapping("api/advisers")
public class AdviserController {

    private final AdviserService adviserService;
    private final StoreAccessService storeAccess;

    @GetMapping
    public List<AdviserResponse> getAllAdvisers(
            @CurrentStore Long storeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate cutoffDate,
            @RequestParam(defaultValue = "false") boolean sellingOnly) {
        LocalDate effective = cutoffDate != null ? cutoffDate : LocalDate.now().minusDays(1);
        return adviserService.getAdvisers(storeId, effective, sellingOnly);
    }

    @GetMapping("{id}/commissions/monthly")
    public List<Double> getMonthlyCommissions(@CurrentStore Long storeId, @PathVariable Long id, @RequestParam int year) {
        return adviserService.getMonthlyCommissions(storeId, id, year);
    }

    @GetMapping("{id}")
    public AdviserResponse getAdviserById(@CurrentStore Long storeId, @PathVariable Long id) {
        return adviserService.getAdviserById(storeId, id);
    }

    @PostMapping
    public AdviserResponse CreateAdviser(@AuthenticationPrincipal UserDetailsImpl user, @CurrentStore Long storeId,
            @RequestBody AdviserRequest adviser) {
        storeAccess.requireWrite(user, storeId);
        return adviserService.create(storeId, adviser);
    }

    @PutMapping("{id}")
    public AdviserResponse updateAdviser(@AuthenticationPrincipal UserDetailsImpl user, @CurrentStore Long storeId,
            @PathVariable Long id, @RequestBody AdviserRequest adviser) {
        storeAccess.requireWrite(user, storeId);
        return adviserService.update(storeId, id, adviser);
    }

    @DeleteMapping("{id}")
    public void deleteAdviser(@AuthenticationPrincipal UserDetailsImpl user, @CurrentStore Long storeId, @PathVariable Long id) {
        storeAccess.requireWrite(user, storeId);
        adviserService.delete(storeId, id);
    }
}
