package com.fcastro.backend_kpis_management.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.fcastro.backend_kpis_management.model.dto.admin.CommissionConfigRequest;
import com.fcastro.backend_kpis_management.model.dto.admin.CommissionConfigResponse;
import com.fcastro.backend_kpis_management.services.AppConfigService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Comisión global (§7.3): porcentaje base y umbral, y "aplicar a todas". */
@RestController
@RequestMapping("/api/admin/config/commission")
@PreAuthorize("hasAuthority('GLOBAL_CONFIG')")
@RequiredArgsConstructor
public class AdminConfigController {

    private final AppConfigService appConfig;

    @GetMapping
    public ResponseEntity<CommissionConfigResponse> get() {
        return ResponseEntity.ok(appConfig.commissionConfig());
    }

    @PutMapping
    public ResponseEntity<CommissionConfigResponse> update(@Valid @RequestBody CommissionConfigRequest request) {
        return ResponseEntity.ok(appConfig.updateCommission(request));
    }

    @PostMapping("/apply-to-all")
    public ResponseEntity<CommissionConfigResponse> applyToAll() {
        return ResponseEntity.ok(appConfig.applyThresholdToAllStores());
    }
}
