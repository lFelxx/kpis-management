package com.fcastro.backend_kpis_management.model.dto.admin;

import java.util.List;

import com.fcastro.backend_kpis_management.model.entities.User;
import com.fcastro.backend_kpis_management.model.entities.Zone;
import com.fcastro.backend_kpis_management.model.enums.Role;

/** Nunca lleva la contraseña ni su hash. */
public record AdminUserResponse(Long id, String username, String email, Boolean active, Role role, Long storeId,
        List<Long> zoneIds) {

    public static AdminUserResponse of(User u) {
        return new AdminUserResponse(u.getId(), u.getUsername(), u.getEmail(), u.getActive(), u.getRole(),
                u.getStore() != null ? u.getStore().getId() : null,
                u.getZones().stream().map(Zone::getId).sorted().toList());
    }
}
