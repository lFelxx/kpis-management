package com.fcastro.backend_kpis_management.repositories;

import com.fcastro.backend_kpis_management.model.entities.WeeklySchedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface WeeklyScheduleRepository extends JpaRepository<WeeklySchedule, Long> {

    boolean existsByStoreIdAndWeekStart(Long storeId, LocalDate weekStart);

    List<WeeklySchedule> findByStoreIdOrderByWeekStartDesc(Long storeId);
}
