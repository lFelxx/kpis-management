package com.fcastro.backend_kpis_management.controllers;

import com.fcastro.backend_kpis_management.model.dto.schedule.ShiftTemplateRequest;
import com.fcastro.backend_kpis_management.model.dto.schedule.ShiftTemplateResponse;
import com.fcastro.backend_kpis_management.security.CurrentStore;
import com.fcastro.backend_kpis_management.security.StoreAccessService;
import com.fcastro.backend_kpis_management.services.ShiftTemplateService;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/shift-templates")
@RequiredArgsConstructor
public class ShiftTemplateController {

    private final ShiftTemplateService shiftTemplateService;
    private final StoreAccessService storeAccess;

    @GetMapping
    public ResponseEntity<List<ShiftTemplateResponse>> getAll(@AuthenticationPrincipal UserDetailsImpl user,
                                                              @CurrentStore Long storeId) {
        storeAccess.requireStore(user, storeId);
        return ResponseEntity.ok(shiftTemplateService.getAll(storeId));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('DATA_WRITE')")
    public ResponseEntity<ShiftTemplateResponse> create(@AuthenticationPrincipal UserDetailsImpl user,
            @CurrentStore Long storeId, @RequestBody ShiftTemplateRequest request) {
        storeAccess.requireWrite(user, storeId);
        return ResponseEntity.status(HttpStatus.CREATED).body(shiftTemplateService.create(storeId, request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('DATA_WRITE')")
    public ResponseEntity<ShiftTemplateResponse> update(@AuthenticationPrincipal UserDetailsImpl user,
            @CurrentStore Long storeId, @PathVariable Long id, @RequestBody ShiftTemplateRequest request) {
        storeAccess.requireWrite(user, storeId);
        return ResponseEntity.ok(shiftTemplateService.update(storeId, id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('DATA_WRITE')")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserDetailsImpl user,
                                       @CurrentStore Long storeId, @PathVariable Long id) {
        storeAccess.requireWrite(user, storeId);
        shiftTemplateService.delete(storeId, id);
        return ResponseEntity.noContent().build();
    }
}
