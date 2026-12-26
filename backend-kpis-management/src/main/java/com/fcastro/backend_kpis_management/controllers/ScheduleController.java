package com.fcastro.backend_kpis_management.controllers;

import com.fcastro.backend_kpis_management.model.dto.schedule.*;
import com.fcastro.backend_kpis_management.security.CurrentStore;
import com.fcastro.backend_kpis_management.security.StoreAccessService;
import com.fcastro.backend_kpis_management.services.ScheduleExcelExportService;
import com.fcastro.backend_kpis_management.services.ScheduleGeneratorService;
import com.fcastro.backend_kpis_management.services.ScheduleService;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/schedule")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;
    private final ScheduleGeneratorService scheduleGeneratorService;
    private final ScheduleExcelExportService scheduleExcelExportService;
    private final StoreAccessService storeAccess;

    @GetMapping
    public ResponseEntity<List<WeeklyScheduleSummary>> getAll(@AuthenticationPrincipal UserDetailsImpl user,
                                                              @CurrentStore Long storeId) {
        storeAccess.requireStore(user, storeId);
        return ResponseEntity.ok(scheduleService.getAll(storeId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<WeeklyScheduleResponse> getById(@AuthenticationPrincipal UserDetailsImpl user,
                                                          @CurrentStore Long storeId, @PathVariable Long id) {
        storeAccess.requireStore(user, storeId);
        return ResponseEntity.ok(scheduleService.getById(storeId, id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('DATA_WRITE')")
    public ResponseEntity<WeeklyScheduleResponse> create(@AuthenticationPrincipal UserDetailsImpl user,
            @CurrentStore Long storeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart) {
        storeAccess.requireWrite(user, storeId);
        return ResponseEntity.status(HttpStatus.CREATED).body(scheduleService.create(storeId, weekStart));
    }

    @PutMapping("/slots/{slotId}")
    @PreAuthorize("hasAuthority('DATA_WRITE')")
    public ResponseEntity<WeeklyScheduleResponse> updateSlot(@AuthenticationPrincipal UserDetailsImpl user,
            @CurrentStore Long storeId, @PathVariable Long slotId,
            @RequestBody ScheduleSlotUpdateRequest request) {
        storeAccess.requireWrite(user, storeId);
        return ResponseEntity.ok(scheduleService.updateSlot(storeId, slotId, request));
    }

    @PostMapping("/{id}/generate")
    @PreAuthorize("hasAuthority('DATA_WRITE')")
    public ResponseEntity<WeeklyScheduleResponse> generate(@AuthenticationPrincipal UserDetailsImpl user,
                                                           @CurrentStore Long storeId, @PathVariable Long id) {
        storeAccess.requireWrite(user, storeId);
        return ResponseEntity.ok(scheduleGeneratorService.generate(storeId, id));
    }

    @PutMapping("/{id}/publish")
    @PreAuthorize("hasAuthority('DATA_WRITE')")
    public ResponseEntity<WeeklyScheduleResponse> publish(@AuthenticationPrincipal UserDetailsImpl user,
                                                          @CurrentStore Long storeId, @PathVariable Long id) {
        storeAccess.requireWrite(user, storeId);
        return ResponseEntity.ok(scheduleService.publish(storeId, id));
    }

    @PutMapping("/{id}/unpublish")
    @PreAuthorize("hasAuthority('DATA_WRITE')")
    public ResponseEntity<WeeklyScheduleResponse> unpublish(@AuthenticationPrincipal UserDetailsImpl user,
                                                            @CurrentStore Long storeId, @PathVariable Long id) {
        storeAccess.requireWrite(user, storeId);
        return ResponseEntity.ok(scheduleService.unpublish(storeId, id));
    }

    @GetMapping("/{id}/export")
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal UserDetailsImpl user,
                                         @CurrentStore Long storeId, @PathVariable Long id) {
        storeAccess.requireStore(user, storeId);
        var export = scheduleExcelExportService.buildFormat1(storeId, id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        // filename* (RFC 5987): el nombre de la tienda puede llevar tildes
        headers.setContentDisposition(
                ContentDisposition.attachment().filename(export.fileName(), StandardCharsets.UTF_8).build());
        return ResponseEntity.ok().headers(headers).body(export.bytes());
    }

    @DeleteMapping("/{id}/slots")
    @PreAuthorize("hasAuthority('DATA_WRITE')")
    public ResponseEntity<WeeklyScheduleResponse> clearSlots(@AuthenticationPrincipal UserDetailsImpl user,
                                                             @CurrentStore Long storeId, @PathVariable Long id) {
        storeAccess.requireWrite(user, storeId);
        return ResponseEntity.ok(scheduleService.clearSlots(storeId, id));
    }

    @PutMapping("/team-order")
    @PreAuthorize("hasAuthority('DATA_WRITE')")
    public ResponseEntity<Void> reorderTeam(@AuthenticationPrincipal UserDetailsImpl user,
                                            @CurrentStore Long storeId, @RequestBody TeamOrderRequest request) {
        storeAccess.requireWrite(user, storeId);
        scheduleService.reorderTeam(storeId, request.adviserIds());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/config")
    public ResponseEntity<ScheduleConfigResponse> getConfig(@AuthenticationPrincipal UserDetailsImpl user,
                                                            @CurrentStore Long storeId) {
        storeAccess.requireStore(user, storeId);
        return ResponseEntity.ok(scheduleService.getConfig(storeId));
    }

    @PutMapping("/config")
    @PreAuthorize("hasAuthority('DATA_WRITE')")
    public ResponseEntity<ScheduleConfigResponse> saveConfig(@AuthenticationPrincipal UserDetailsImpl user,
            @CurrentStore Long storeId, @RequestBody ScheduleConfigRequest request) {
        storeAccess.requireWrite(user, storeId);
        return ResponseEntity.ok(scheduleService.saveConfig(storeId, request));
    }
}
