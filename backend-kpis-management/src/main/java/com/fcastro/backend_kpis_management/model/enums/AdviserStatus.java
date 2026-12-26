package com.fcastro.backend_kpis_management.model.enums;

public enum AdviserStatus {
    ACTIVE,
    INACTIVE,
    /** Borrado lógico: no se lista, no se edita ni se reactiva. */
    DELETED;

    /** Traduce el booleano `active` de la API (null cuenta como inactivo, igual que antes). */
    public static AdviserStatus fromActive(Boolean active) {
        return Boolean.TRUE.equals(active) ? ACTIVE : INACTIVE;
    }
}
