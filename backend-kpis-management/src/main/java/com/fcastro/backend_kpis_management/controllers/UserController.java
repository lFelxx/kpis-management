package com.fcastro.backend_kpis_management.controllers;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fcastro.backend_kpis_management.model.dto.user.UserResponse;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.fcastro.backend_kpis_management.model.dto.user.ChangePasswordRequest;
import com.fcastro.backend_kpis_management.services.AccountService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UserController {

    private final AccountService accountService;

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(Authentication authentication) {
        return ResponseEntity.ok(accountService.currentUser((UserDetailsImpl) authentication.getPrincipal()));
    }

    /** Cambia la contraseña del usuario autenticado; exige la actual. */
    @PutMapping("/me/password")
    public ResponseEntity<Void> changePassword(Authentication authentication, @Valid @RequestBody ChangePasswordRequest request) {
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
        accountService.changePassword(userDetails.getId(), request);
        return ResponseEntity.noContent().build();
    }

    
}
