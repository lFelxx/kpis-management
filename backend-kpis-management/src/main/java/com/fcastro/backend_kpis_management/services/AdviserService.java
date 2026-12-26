package com.fcastro.backend_kpis_management.services;

import java.time.LocalDate;
import java.util.List;

import com.fcastro.backend_kpis_management.model.dto.adviser.AdviserRequest;
import com.fcastro.backend_kpis_management.model.dto.adviser.AdviserResponse;
import com.fcastro.backend_kpis_management.model.dto.sale.SaleRequest;
import com.fcastro.backend_kpis_management.model.dto.sale.WeekSale;

public interface AdviserService {
    List<AdviserResponse> getAdvisers(Long storeId, LocalDate cutoffDate, boolean sellingOnly);

    AdviserResponse create(Long storeId, AdviserRequest adviser);

    AdviserResponse update(Long storeId, Long id, AdviserRequest adviser);

    void delete(Long storeId, Long id);

    WeekSale addSale(Long storeId, SaleRequest request);

    AdviserResponse getAdviserById(Long storeId, Long id);

    List<Double> getMonthlyCommissions(Long storeId, Long adviserId, int year);

    /** Asesor de la tienda indicada: 404 si no existe, 403 si es de otra tienda, 400 si está DELETED. */
    com.fcastro.backend_kpis_management.model.entities.Adviser requireEditable(Long storeId, Long adviserId);

    /** Para lecturas: 404 si no existe o está DELETED, 403 si es de otra tienda. */
    com.fcastro.backend_kpis_management.model.entities.Adviser requireReadable(Long storeId, Long adviserId);

}