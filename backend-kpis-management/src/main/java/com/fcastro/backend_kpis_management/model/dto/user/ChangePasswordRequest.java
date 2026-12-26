package com.fcastro.backend_kpis_management.model.dto.user;

import jakarta.validation.constraints.NotBlank;

public record ChangePasswordRequest(
        @NotBlank(message = "La contraseña actual es obligatoria") String currentPassword,
        @NotBlank(message = "La contraseña nueva es obligatoria") String newPassword) {
}
