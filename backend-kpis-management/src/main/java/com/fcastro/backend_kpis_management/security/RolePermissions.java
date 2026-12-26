package com.fcastro.backend_kpis_management.security;

import static com.fcastro.backend_kpis_management.model.enums.Permission.*;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import com.fcastro.backend_kpis_management.model.enums.Permission;
import com.fcastro.backend_kpis_management.model.enums.Role;

/** Mapeo rol → permisos de la §6.2. Dar a COMPANY_ADMIN la gestión de tiendas es añadir STORES_MANAGE a su línea. */
public final class RolePermissions {

    private static final Map<Role, Set<Permission>> BY_ROLE = Map.of(
            Role.PLATFORM_ADMIN, EnumSet.allOf(Permission.class),
            Role.COMPANY_ADMIN, EnumSet.of(DATA_READ, DATA_WRITE, SCHEDULE_WRITE, REPORTS_EXPORT, VIEW_ALL_STORES, STORES_VIEW),
            Role.NATIONAL_MANAGER, EnumSet.of(DATA_READ, REPORTS_EXPORT, VIEW_ALL_STORES, STORES_VIEW),
            Role.ZONE_COORDINATOR, EnumSet.of(DATA_READ, DATA_WRITE, REPORTS_EXPORT, STORES_VIEW),
            Role.STORE_ADMIN, EnumSet.of(DATA_READ, DATA_WRITE, SCHEDULE_WRITE, REPORTS_EXPORT),
            Role.ADVISER, EnumSet.noneOf(Permission.class));

    private RolePermissions() {}

    /** Conjunto inmutable y en el orden del enum. */
    public static Set<Permission> of(Role role) {
        return Collections.unmodifiableSet(BY_ROLE.get(role));
    }
}
