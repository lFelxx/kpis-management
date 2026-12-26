package com.fcastro.backend_kpis_management.repositories;


import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.model.enums.TeamRole;

public interface AdviserRepository extends JpaRepository<Adviser, Long> {
    @Query("SELECT a FROM Adviser a LEFT JOIN FETCH a.goals WHERE a.id = :id")
    Optional<Adviser> findByIdWithGoals(@Param("id") Long id);

    @Query("SELECT a FROM Adviser a LEFT JOIN FETCH a.monthlySummaries WHERE a.id = :id")
    Optional<Adviser> findByIdWithMonthlySummaries(@Param("id") Long id);

    /** Asesores de una tienda que no están borrados (activos e inactivos). */
    @Query("SELECT a FROM Adviser a WHERE a.store.id = :storeId "
            + "AND a.status <> com.fcastro.backend_kpis_management.model.enums.AdviserStatus.DELETED")
    List<Adviser> findVisibleByStore(@Param("storeId") Long storeId);

    /** Activos de una tienda que venden y aplican a metas. */
    @Query("SELECT a FROM Adviser a WHERE a.store.id = :storeId "
            + "AND a.status = com.fcastro.backend_kpis_management.model.enums.AdviserStatus.ACTIVE "
            + "AND a.teamRole NOT IN :excludedRoles")
    List<Adviser> findActiveSellingByStore(@Param("storeId") Long storeId, @Param("excludedRoles") List<TeamRole> excludedRoles);

    /** Todos los activos de una tienda — para horarios. */
    @Query("SELECT a FROM Adviser a WHERE a.store.id = :storeId AND a.status = com.fcastro.backend_kpis_management.model.enums.AdviserStatus.ACTIVE")
    List<Adviser> findActiveByStore(@Param("storeId") Long storeId);

}
