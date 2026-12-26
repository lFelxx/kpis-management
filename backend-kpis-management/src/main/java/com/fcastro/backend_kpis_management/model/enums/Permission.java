package com.fcastro.backend_kpis_management.model.enums;

/** Permisos con los que trabajan el JWT y Spring Security (spec §6.2). */
public enum Permission {
    DATA_READ,
    /** CSV, presupuesto, metas, asesores. */
    DATA_WRITE,
    /** Crear y editar horarios, turnos y reglas de generación (el coordinador de zona solo los ve). */
    SCHEDULE_WRITE,
    REPORTS_EXPORT,
    VIEW_ALL_STORES,
    /** Listar zonas y tiendas. */
    STORES_VIEW,
    /** CRUD de zonas, tiendas y usuarios. */
    STORES_MANAGE,
    /** Comisión global. */
    GLOBAL_CONFIG
}
