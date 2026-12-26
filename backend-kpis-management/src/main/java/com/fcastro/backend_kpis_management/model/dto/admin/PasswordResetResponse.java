package com.fcastro.backend_kpis_management.model.dto.admin;

/** Contraseña temporal: se devuelve solo en la respuesta del reseteo, no se guarda en claro ni se registra. */
public record PasswordResetResponse(String temporaryPassword) {}
