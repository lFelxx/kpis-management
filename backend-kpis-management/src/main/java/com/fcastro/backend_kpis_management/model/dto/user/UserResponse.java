package com.fcastro.backend_kpis_management.model.dto.user;

import java.util.List;

import com.fcastro.backend_kpis_management.model.enums.Role;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserResponse {
    private Long id;
    private String username;
    private String email;
    private Boolean active;
    private Role role;
    private List<String> permissions;
    private boolean mustChangePassword;
    /** Zona de su tienda, o las zonas que coordina; vacía para roles con todas las tiendas. */
    private List<String> zoneNames;
}
