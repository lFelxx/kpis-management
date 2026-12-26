package com.fcastro.backend_kpis_management.model.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Configuración global clave-valor (p. ej. commission.base_pct, commission.threshold_pct). */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "app_config")
public class AppConfig {

    @Id
    @Column(name = "config_key", length = 100)
    private String configKey;

    @Column(name = "config_value", nullable = false)
    private String configValue;
}
