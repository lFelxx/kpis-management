package com.fcastro.backend_kpis_management.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.fcastro.backend_kpis_management.model.dto.admin.StoreRequest;
import com.fcastro.backend_kpis_management.model.dto.admin.StoreResponse;
import com.fcastro.backend_kpis_management.model.dto.admin.ZoneRequest;
import com.fcastro.backend_kpis_management.model.dto.admin.ZoneResponse;
import com.fcastro.backend_kpis_management.services.StoreCatalogService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** CRUD de zonas y tiendas de la plataforma (§7.3). DELETE desactiva (status INACTIVE), nunca borra. */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAuthority('STORES_MANAGE')")
@RequiredArgsConstructor
public class AdminCatalogController {

    private final StoreCatalogService catalog;

    @GetMapping("/zones")
    public ResponseEntity<List<ZoneResponse>> zones() {
        return ResponseEntity.ok(catalog.listZones());
    }

    @PostMapping("/zones")
    public ResponseEntity<ZoneResponse> createZone(@Valid @RequestBody ZoneRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalog.createZone(request));
    }

    @PutMapping("/zones/{id}")
    public ResponseEntity<ZoneResponse> updateZone(@PathVariable Long id, @Valid @RequestBody ZoneRequest request) {
        return ResponseEntity.ok(catalog.updateZone(id, request));
    }

    @DeleteMapping("/zones/{id}")
    public ResponseEntity<Void> deleteZone(@PathVariable Long id) {
        catalog.deactivateZone(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stores")
    public ResponseEntity<List<StoreResponse>> stores() {
        return ResponseEntity.ok(catalog.listStores());
    }

    @PostMapping("/stores")
    public ResponseEntity<StoreResponse> createStore(@Valid @RequestBody StoreRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalog.createStore(request));
    }

    @PutMapping("/stores/{id}")
    public ResponseEntity<StoreResponse> updateStore(@PathVariable Long id, @Valid @RequestBody StoreRequest request) {
        return ResponseEntity.ok(catalog.updateStore(id, request));
    }

    @DeleteMapping("/stores/{id}")
    public ResponseEntity<Void> deleteStore(@PathVariable Long id) {
        catalog.deactivateStore(id);
        return ResponseEntity.noContent().build();
    }
}
