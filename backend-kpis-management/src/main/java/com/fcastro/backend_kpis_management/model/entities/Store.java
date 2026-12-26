package com.fcastro.backend_kpis_management.model.entities;

import java.time.LocalDateTime;

import com.fcastro.backend_kpis_management.model.enums.EntityStatus;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "store")
public class Store {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** CODIGO_DE_SUCURSAL del CSV del POS (La Estación = 036). */
    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, unique = true)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zone_id", nullable = false)
    private Zone zone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EntityStatus status = EntityStatus.ACTIVE;

    /** Null = usa el umbral global de app_config. */
    @Column(name = "commission_threshold_pct")
    private Double commissionThresholdPct;

    /** Ubicación para el mapa; null = la tienda solo aparece en la lista. */
    private Double latitude;
    private Double longitude;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
