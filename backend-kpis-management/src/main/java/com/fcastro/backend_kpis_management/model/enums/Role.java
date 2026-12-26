package com.fcastro.backend_kpis_management.model.enums;

/** Rol del usuario de la app (spec §6.1). Los permisos de cada uno viven en {@code RolePermissions}. */
public enum Role {
    PLATFORM_ADMIN,
    COMPANY_ADMIN,
    NATIONAL_MANAGER,
    ZONE_COORDINATOR,
    STORE_ADMIN,
    ADVISER
}
