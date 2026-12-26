package com.fcastro.backend_kpis_management.repositories;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.fcastro.backend_kpis_management.model.entities.MonthlySummary;

public interface MonthlySummaryRepository extends JpaRepository<MonthlySummary, Long> {
    Optional<MonthlySummary> findByAdviserIdAndYearAndMonth(Long adviserId, int year, int month);

    @Query("SELECT s FROM MonthlySummary s WHERE s.adviser.store.id = :storeId AND s.year = :year AND s.month = :month")
    List<MonthlySummary> findByStoreAndYearAndMonth(@Param("storeId") Long storeId, @Param("year") int year, @Param("month") int month);

    List<MonthlySummary> findByAdviserIdAndYearLessThanEqualOrderByYearAscMonthAsc(Long adviserId, int year);

    List<MonthlySummary> findByAdviserIdInAndYearLessThanEqualOrderByAdviserIdAscYearAscMonthAsc(Collection<Long> adviserIds, int year);

    List<MonthlySummary> findByAdviserIdAndYearOrderByMonthAsc(Long adviserId, int year);
}
