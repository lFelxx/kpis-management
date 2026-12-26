package com.fcastro.backend_kpis_management.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.fcastro.backend_kpis_management.model.dto.admin.AdminUserRequest;
import com.fcastro.backend_kpis_management.model.dto.admin.AdminUserResponse;
import com.fcastro.backend_kpis_management.model.dto.admin.PasswordResetResponse;
import com.fcastro.backend_kpis_management.services.AdminUserService;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** CRUD de usuarios (§7.3). DELETE desactiva (active=false). */
@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasAuthority('STORES_MANAGE')")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUsers;

    @GetMapping
    public ResponseEntity<List<AdminUserResponse>> list() {
        return ResponseEntity.ok(adminUsers.list());
    }

    @PostMapping
    public ResponseEntity<AdminUserResponse> create(@AuthenticationPrincipal UserDetailsImpl user,
            @Valid @RequestBody AdminUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminUsers.create(user, request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AdminUserResponse> update(@AuthenticationPrincipal UserDetailsImpl user, @PathVariable Long id,
            @Valid @RequestBody AdminUserRequest request) {
        return ResponseEntity.ok(adminUsers.update(user, id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserDetailsImpl user, @PathVariable Long id) {
        adminUsers.delete(user, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reset-password")
    public ResponseEntity<PasswordResetResponse> resetPassword(@AuthenticationPrincipal UserDetailsImpl user,
            @PathVariable Long id) {
        return ResponseEntity.ok(adminUsers.resetPassword(user, id));
    }
}
