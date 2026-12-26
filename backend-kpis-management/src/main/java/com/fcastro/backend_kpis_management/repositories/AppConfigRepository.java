package com.fcastro.backend_kpis_management.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fcastro.backend_kpis_management.model.entities.AppConfig;

public interface AppConfigRepository extends JpaRepository<AppConfig, String> {
}
