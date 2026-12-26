package com.fcastro.backend_kpis_management.services;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fcastro.backend_kpis_management.model.dto.admin.CommissionConfigRequest;
import com.fcastro.backend_kpis_management.model.dto.admin.CommissionConfigResponse;
import com.fcastro.backend_kpis_management.model.dto.admin.StoreResponse;
import com.fcastro.backend_kpis_management.model.entities.AppConfig;

import com.fcastro.backend_kpis_management.repositories.AppConfigRepository;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;

import lombok.RequiredArgsConstructor;

/** Parámetros de comisión: app_config (global) y umbral propio de la tienda. Sin valores por defecto en código. */
@Service
@RequiredArgsConstructor
public class AppConfigService {

    static final String BASE_PCT = "commission.base_pct";
    static final String THRESHOLD_PCT = "commission.threshold_pct";

    private final AppConfigRepository appConfigRepository;
    private final StoreRepository storeRepository;

    public BigDecimal commissionBasePct() {
        return new BigDecimal(required(BASE_PCT));
    }

    /** Umbral propio de la tienda si lo tiene; si no, el global. */
    public double commissionThresholdPct(Long storeId) {
        Double own = storeRepository.findById(storeId)
                .orElseThrow(() -> new IllegalStateException("Tienda inexistente: " + storeId))
                .getCommissionThresholdPct();
        return own != null ? own : Double.parseDouble(required(THRESHOLD_PCT));
    }

    /** Pantalla de comisión global (§7.3, GLOBAL_CONFIG): valores globales y tiendas con umbral propio. */
    @Transactional(readOnly = true)
    public CommissionConfigResponse commissionConfig() {
        return new CommissionConfigResponse(commissionBasePct(), new BigDecimal(required(THRESHOLD_PCT)),
                storeRepository.findByCommissionThresholdPctIsNotNullOrderByNameAsc().stream().map(StoreResponse::of).toList());
    }

    @Transactional
    public CommissionConfigResponse updateCommission(CommissionConfigRequest req) {
        appConfigRepository.save(new AppConfig(BASE_PCT, req.basePct().toPlainString()));
        appConfigRepository.save(new AppConfig(THRESHOLD_PCT, req.thresholdPct().toPlainString()));
        return commissionConfig();
    }

    /** "Aplicar a todas": borra el umbral propio de cada tienda, que pasan a usar el global. */
    @Transactional
    public CommissionConfigResponse applyThresholdToAllStores() {
        storeRepository.findByCommissionThresholdPctIsNotNullOrderByNameAsc().forEach(s -> s.setCommissionThresholdPct(null));
        storeRepository.flush();
        return commissionConfig();
    }

    private String required(String key) {
        return appConfigRepository.findById(key)
                .orElseThrow(() -> new IllegalStateException("Falta la configuración global '" + key + "' en app_config"))
                .getConfigValue();
    }
}
