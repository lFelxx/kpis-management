package com.fcastro.backend_kpis_management.repositories;

import com.fcastro.backend_kpis_management.model.entities.BudgetTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BudgetTemplateRepository extends JpaRepository<BudgetTemplate, Long> {
    Optional<BudgetTemplate> findByStoreIdAndYearAndMonth(Long storeId, int year, int month);
    boolean existsByStoreIdAndYearAndMonth(Long storeId, int year, int month);
}
