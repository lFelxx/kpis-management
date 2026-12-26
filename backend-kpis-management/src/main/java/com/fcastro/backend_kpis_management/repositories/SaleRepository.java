package com.fcastro.backend_kpis_management.repositories;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.model.entities.Sale;

public interface SaleRepository extends JpaRepository<Sale, Long> {
    List<Sale> findByAdviserAndSaleDateBetween(Adviser adviser, LocalDate startDate, LocalDate endDate);

    /** Una fila por venta (mismo orden que el acceso por asesor: asesor, id), de varios asesores a la vez. */
    @Query("SELECT new com.fcastro.backend_kpis_management.repositories.SaleRepository$DailySale(s.adviser.id, s.saleDate, s.amount) "
            + "FROM Sale s WHERE s.adviser.id IN :adviserIds AND s.saleDate BETWEEN :from AND :to "
            + "ORDER BY s.adviser.id, s.id")
    List<DailySale> findDailySales(@Param("adviserIds") Collection<Long> adviserIds,
                                   @Param("from") LocalDate from, @Param("to") LocalDate to);

    record DailySale(Long adviserId, LocalDate date, Double amount) {}

    /** Venta de toda la tienda por día (incluye asesores inactivos: es la venta real del local). */
    @Query("SELECT new com.fcastro.backend_kpis_management.repositories.SaleRepository$StoreDay(s.saleDate, SUM(s.amount)) "
            + "FROM Sale s WHERE s.adviser.store.id = :storeId AND s.saleDate BETWEEN :from AND :to GROUP BY s.saleDate")
    List<StoreDay> sumByStoreAndDay(@Param("storeId") Long storeId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    record StoreDay(LocalDate date, Double amount) {}

    @Modifying
    @Query("DELETE FROM Sale s WHERE s.adviser = :adviser AND s.saleDate BETWEEN :start AND :end")
    void deleteByAdviserAndSaleDateBetween(@Param("adviser") Adviser adviser,
                                           @Param("start") LocalDate start,
                                           @Param("end") LocalDate end);
}
