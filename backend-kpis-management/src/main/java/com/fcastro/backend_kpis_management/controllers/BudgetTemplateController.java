package com.fcastro.backend_kpis_management.controllers;

import com.fcastro.backend_kpis_management.model.dto.budget.BudgetTemplateResponse;
import com.fcastro.backend_kpis_management.model.dto.budget.UpdateAdviserCountRequest;
import com.fcastro.backend_kpis_management.services.BudgetTemplateService;
import com.fcastro.backend_kpis_management.security.CurrentStore;
import com.fcastro.backend_kpis_management.security.StoreAccessService;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/budget-template")
@RequiredArgsConstructor
public class BudgetTemplateController {

    private final BudgetTemplateService budgetTemplateService;
    private final StoreAccessService storeAccess;

    @PostMapping("/upload")
    public ResponseEntity<BudgetTemplateResponse> upload(
            @AuthenticationPrincipal UserDetailsImpl user, @CurrentStore Long storeId,
            @RequestParam("file") MultipartFile file,
            @RequestParam int year,
            @RequestParam int month) throws IOException {

        storeAccess.requireWrite(user, storeId);
        BudgetTemplateResponse response = budgetTemplateService.upload(storeId, file.getInputStream(), year, month);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{year}/{month}")
    public ResponseEntity<BudgetTemplateResponse> getByYearAndMonth(
            @CurrentStore Long storeId,
            @PathVariable int year,
            @PathVariable int month) {

        return ResponseEntity.ok(budgetTemplateService.getByYearAndMonth(storeId, year, month));
    }

    @PutMapping("/{year}/{month}/day/{date}/advisers")
    public ResponseEntity<BudgetTemplateResponse> updateAdviserCount(
            @AuthenticationPrincipal UserDetailsImpl user, @CurrentStore Long storeId,
            @PathVariable int year,
            @PathVariable int month,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @Valid @RequestBody UpdateAdviserCountRequest request) {

        storeAccess.requireWrite(user, storeId);
        return ResponseEntity.ok(
                budgetTemplateService.updateAdviserCount(storeId, year, month, date, request.getAdviserCount())
        );
    }

    @PutMapping("/{year}/{month}/day/{date}/reset-override")
    public ResponseEntity<Void> resetManualOverride(
            @AuthenticationPrincipal UserDetailsImpl user, @CurrentStore Long storeId,
            @PathVariable int year,
            @PathVariable int month,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        storeAccess.requireWrite(user, storeId);
        budgetTemplateService.resetManualOverride(storeId, year, month, date);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{year}/{month}/day/{date}/exclusions/{adviserId}")
    public ResponseEntity<BudgetTemplateResponse> toggleAdviserExclusion(
            @AuthenticationPrincipal UserDetailsImpl user, @CurrentStore Long storeId,
            @PathVariable int year,
            @PathVariable int month,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @PathVariable Long adviserId) {

        storeAccess.requireWrite(user, storeId);
        return ResponseEntity.ok(
                budgetTemplateService.toggleAdviserExclusion(storeId, year, month, date, adviserId)
        );
    }
}
