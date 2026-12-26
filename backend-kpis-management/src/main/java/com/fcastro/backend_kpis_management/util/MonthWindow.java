package com.fcastro.backend_kpis_management.util;

import java.time.LocalDate;

/** Ventana de un mes: primer día, último día y fecha de corte (hasta dónde hay datos). */
public record MonthWindow(LocalDate first, LocalDate last, LocalDate cutoff) {

    public static MonthWindow of(int year, int month, LocalDate cutoff) {
        LocalDate first = LocalDate.of(year, month, 1);
        return new MonthWindow(first, first.withDayOfMonth(first.lengthOfMonth()), cutoff);
    }

    /** Días ya transcurridos del mes a la fecha de corte: 0 si el mes todavía no empieza. */
    public int elapsedDays() {
        return cutoff.isBefore(first) ? 0 : cutoff.getDayOfMonth();
    }
}
