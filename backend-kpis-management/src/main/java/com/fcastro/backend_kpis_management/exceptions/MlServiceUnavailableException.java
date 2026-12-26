package com.fcastro.backend_kpis_management.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** El ML service no respondió a tiempo; GlobalExceptionHandler la responde como 503. */
public class MlServiceUnavailableException extends ResponseStatusException {
    public MlServiceUnavailableException() {
        super(HttpStatus.SERVICE_UNAVAILABLE, "El servicio de proyección no respondió");
    }
}
