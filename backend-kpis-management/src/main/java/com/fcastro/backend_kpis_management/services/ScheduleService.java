package com.fcastro.backend_kpis_management.services;

import com.fcastro.backend_kpis_management.model.dto.schedule.*;
import com.fcastro.backend_kpis_management.model.entities.WeeklySchedule;

import java.time.LocalDate;
import java.util.List;

public interface ScheduleService {

    WeeklyScheduleResponse create(Long storeId, LocalDate weekStart);

    WeeklyScheduleResponse getById(Long storeId, Long id);

    List<WeeklyScheduleSummary> getAll(Long storeId);

    WeeklyScheduleResponse updateSlot(Long storeId, Long slotId, ScheduleSlotUpdateRequest request);

    WeeklyScheduleResponse publish(Long storeId, Long id);

    WeeklyScheduleResponse unpublish(Long storeId, Long id);

    ScheduleConfigResponse getConfig(Long storeId);

    ScheduleConfigResponse saveConfig(Long storeId, ScheduleConfigRequest request);

    WeeklyScheduleResponse clearSlots(Long storeId, Long id);

    void reorderTeam(Long storeId, List<Long> adviserIds);

    /** Horario de la tienda: 404 si no existe, 403 si es de otra tienda. */
    WeeklySchedule requireSchedule(Long storeId, Long id);
}
