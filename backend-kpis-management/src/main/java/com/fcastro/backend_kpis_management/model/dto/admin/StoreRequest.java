package com.fcastro.backend_kpis_management.model.dto.admin;

import com.fcastro.backend_kpis_management.model.enums.EntityStatus;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * code = CODIGO_DE_SUCURSAL del CSV. commissionThresholdPct null = usa el umbral global (también al editar).
 * status null = ACTIVE al crear, sin cambio al editar.
 */
public record StoreRequest(
        @NotBlank @Size(max = 20) String code,
        @NotBlank @Size(max = 255) String name,
        @NotNull Long zoneId,
        EntityStatus status,
        @DecimalMin("0") @DecimalMax("100") Double commissionThresholdPct,
        @DecimalMin("-90") @DecimalMax("90") Double latitude,
        @DecimalMin("-180") @DecimalMax("180") Double longitude) {}
