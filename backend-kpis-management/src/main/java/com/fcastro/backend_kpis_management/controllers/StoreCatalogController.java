package com.fcastro.backend_kpis_management.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fcastro.backend_kpis_management.model.dto.admin.StoreResponse;
import com.fcastro.backend_kpis_management.model.dto.admin.ZoneResponse;
import com.fcastro.backend_kpis_management.services.StoreCatalogService;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;

import lombok.RequiredArgsConstructor;

/** Tiendas y zonas visibles para el usuario (STORES_VIEW): selector de tienda y filtros del dashboard central. */
@RestController
@RequestMapping("/api")
@PreAuthorize("hasAuthority('STORES_VIEW')")
@RequiredArgsConstructor
public class StoreCatalogController {

    private final StoreCatalogService catalog;

    @GetMapping("/stores")
    public ResponseEntity<List<StoreResponse>> stores(@AuthenticationPrincipal UserDetailsImpl user) {
        return ResponseEntity.ok(catalog.visibleStores(user));
    }

    @GetMapping("/zones")
    public ResponseEntity<List<ZoneResponse>> zones(@AuthenticationPrincipal UserDetailsImpl user) {
        return ResponseEntity.ok(catalog.visibleZones(user));
    }
}
