package com.fcastro.backend_kpis_management.model.dto.metrics;

import java.time.LocalDate;

/** Venta de la tienda en un día frente a su presupuesto (0 si el mes no tiene plantilla o el día no tiene peso). */
public record DailyPulseDay(LocalDate date, double sales, double budget) {}
