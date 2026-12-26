package com.fcastro.backend_kpis_management.security;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoint solo de test: no hay controladores de producción con @CurrentStore hasta T14–T18. */
@RestController
public class CurrentStoreProbeController {

    @GetMapping("/api/test-current-store")
    String probe(@CurrentStore Long storeId) {
        return storeId.toString();
    }
}
