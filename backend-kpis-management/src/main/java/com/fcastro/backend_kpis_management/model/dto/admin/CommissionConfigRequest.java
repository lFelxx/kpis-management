package com.fcastro.backend_kpis_management.model.dto.admin;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record CommissionConfigRequest(
        @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal basePct,
        @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal thresholdPct) {}
