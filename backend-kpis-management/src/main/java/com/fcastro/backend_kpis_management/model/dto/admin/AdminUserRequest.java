package com.fcastro.backend_kpis_management.model.dto.admin;

import java.util.List;

import com.fcastro.backend_kpis_management.model.enums.Role;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * password: obligatorio al crear e ignorado al editar (para cambiarlo está reset-password).
 * storeId: obligatorio para STORE_ADMIN y ADVISER. zoneIds: al menos una para ZONE_COORDINATOR.
 * active null = true al crear, sin cambio al editar.
 */
public record AdminUserRequest(
        @NotBlank @Size(min = 3, max = 20) String username,
        @NotBlank @Email String email,
        @Size(min = 6, max = 40) String password,
        @NotNull Role role,
        Long storeId,
        List<Long> zoneIds,
        Boolean active) {}
