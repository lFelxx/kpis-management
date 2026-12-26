package com.fcastro.backend_kpis_management.services;

import com.fcastro.backend_kpis_management.model.dto.schedule.ShiftTemplateRequest;
import com.fcastro.backend_kpis_management.model.dto.schedule.ShiftTemplateResponse;
import com.fcastro.backend_kpis_management.model.entities.ShiftTemplate;

import java.util.List;

public interface ShiftTemplateService {
    List<ShiftTemplateResponse> getAll(Long storeId);
    ShiftTemplateResponse create(Long storeId, ShiftTemplateRequest request);
    ShiftTemplateResponse update(Long storeId, Long id, ShiftTemplateRequest request);
    void delete(Long storeId, Long id);

    /** Turno de la tienda: IllegalArgumentException si no existe, 403 si es de otra tienda. */
    ShiftTemplate requireTemplate(Long storeId, Long id);
}
