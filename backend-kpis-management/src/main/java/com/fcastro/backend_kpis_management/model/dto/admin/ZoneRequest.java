package com.fcastro.backend_kpis_management.model.dto.admin;

import com.fcastro.backend_kpis_management.model.enums.EntityStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** status null = ACTIVE al crear, sin cambio al editar. */
public record ZoneRequest(@NotBlank @Size(max = 255) String name, EntityStatus status) {}
