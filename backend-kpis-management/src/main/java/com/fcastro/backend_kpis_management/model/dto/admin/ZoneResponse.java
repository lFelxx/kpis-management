package com.fcastro.backend_kpis_management.model.dto.admin;

import com.fcastro.backend_kpis_management.model.enums.EntityStatus;

public record ZoneResponse(Long id, String name, EntityStatus status) {}
