package com.fcastro.backend_kpis_management.model.dto.admin;

import java.math.BigDecimal;
import java.util.List;

public record CommissionConfigResponse(BigDecimal basePct, BigDecimal thresholdPct,
        List<StoreResponse> storesWithOwnThreshold) {}
