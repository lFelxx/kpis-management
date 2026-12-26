package com.fcastro.backend_kpis_management.controllers;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fcastro.backend_kpis_management.model.dto.sale.SaleRequest;
import com.fcastro.backend_kpis_management.model.dto.sale.WeekSale;
import com.fcastro.backend_kpis_management.services.SaleService;

import com.fcastro.backend_kpis_management.security.CurrentStore;
import com.fcastro.backend_kpis_management.security.StoreAccessService;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@RestController
@RequestMapping("/api/sales")
@RequiredArgsConstructor
public class SaleController {
    private final SaleService saleService;
    private final StoreAccessService storeAccess;

    @PostMapping("/add")
    public ResponseEntity<WeekSale> addSale(@AuthenticationPrincipal UserDetailsImpl user, @CurrentStore Long storeId,
            @RequestBody SaleRequest request) {
        storeAccess.requireWrite(user, storeId);
        return ResponseEntity.ok(saleService.processSale(storeId, request));
    }
}
