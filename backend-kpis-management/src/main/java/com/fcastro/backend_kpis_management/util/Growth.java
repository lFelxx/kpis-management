package com.fcastro.backend_kpis_management.util;

public final class Growth {

    private Growth() {}

    /** Crecimiento porcentual; sin base previa: 100 si hay venta actual, 0 si no. */
    public static double percent(double previous, double current) {
        if (previous == 0.0) return current > 0.0 ? 100.0 : 0.0;
        return ((current - previous) / previous) * 100.0;
    }
}
