package com.fcastro.backend_kpis_management.repositories;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.fcastro.backend_kpis_management.model.entities.Store;
import com.fcastro.backend_kpis_management.model.enums.EntityStatus;

public interface StoreRepository extends JpaRepository<Store, Long> {

    Optional<Store> findFirstByOrderByIdAsc();

    @Query("select s.id from Store s where s.status = :status")
    List<Long> findIdsByStatus(EntityStatus status);

    @Query("select s.id from Store s where s.status = :status and s.zone.id in :zoneIds")
    List<Long> findIdsByStatusAndZoneIdIn(EntityStatus status, Collection<Long> zoneIds);

    @Query("select s from Store s join fetch s.zone where s.id in :ids")
    List<Store> findWithZoneByIdIn(Collection<Long> ids);

    boolean existsByIdAndStatus(Long id, EntityStatus status);

    Optional<Store> findByCode(String code);

    Optional<Store> findByName(String name);

    List<Store> findByCommissionThresholdPctIsNotNullOrderByNameAsc();

}
