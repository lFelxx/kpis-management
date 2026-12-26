package com.fcastro.backend_kpis_management.model.dto.admin;

import java.time.LocalDateTime;

import com.fcastro.backend_kpis_management.model.entities.Store;
import com.fcastro.backend_kpis_management.model.enums.EntityStatus;

public record StoreResponse(Long id, String code, String name, Long zoneId, String zoneName, EntityStatus status,
        Double commissionThresholdPct, Double latitude, Double longitude, LocalDateTime createdAt) {

    public static StoreResponse of(Store s) {
        return new StoreResponse(s.getId(), s.getCode(), s.getName(), s.getZone().getId(), s.getZone().getName(),
                s.getStatus(), s.getCommissionThresholdPct(), s.getLatitude(), s.getLongitude(), s.getCreatedAt());
    }
}
