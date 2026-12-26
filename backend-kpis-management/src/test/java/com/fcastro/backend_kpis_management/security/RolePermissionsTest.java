package com.fcastro.backend_kpis_management.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.fcastro.backend_kpis_management.model.enums.Permission;
import com.fcastro.backend_kpis_management.model.enums.Role;

/** Tabla de la §6.2 del spec, celda por celda (6 roles × 8 permisos). ADVISER no tiene pantallas: sin permisos. */
class RolePermissionsTest {

    private static final Role[] COLUMNAS = {
            Role.PLATFORM_ADMIN, Role.COMPANY_ADMIN, Role.NATIONAL_MANAGER,
            Role.ZONE_COORDINATOR, Role.STORE_ADMIN, Role.ADVISER };

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
            # permiso       | PLATFORM_ADMIN | COMPANY_ADMIN | NATIONAL_MANAGER | ZONE_COORDINATOR | STORE_ADMIN | ADVISER
            DATA_READ       | x | x | x | x | x | -
            DATA_WRITE      | x | x | - | x | x | -
            SCHEDULE_WRITE  | x | x | - | - | x | -
            REPORTS_EXPORT  | x | x | x | x | x | -
            VIEW_ALL_STORES | x | x | x | - | - | -
            STORES_VIEW     | x | x | x | x | - | -
            STORES_MANAGE   | x | - | - | - | - | -
            GLOBAL_CONFIG   | x | - | - | - | - | -
            """)
    void tablaDePermisos(String permiso, String pa, String ca, String nm, String zc, String sa, String adv) {
        Permission p = Permission.valueOf(permiso);
        String[] celdas = { pa, ca, nm, zc, sa, adv };
        for (int i = 0; i < COLUMNAS.length; i++) {
            assertThat(RolePermissions.of(COLUMNAS[i]).contains(p))
                    .as(COLUMNAS[i] + " / " + permiso)
                    .isEqualTo("x".equals(celdas[i]));
        }
    }

    @Test
    void laTablaCubreTodosLosRolesYPermisos() {
        assertThat(Role.values()).containsExactlyInAnyOrder(COLUMNAS);
        assertThat(Permission.values()).hasSize(8);
    }
}
