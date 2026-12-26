package com.fcastro.backend_kpis_management.services;

import com.fcastro.backend_kpis_management.model.dto.authentication.AuthenticationRequest;
import com.fcastro.backend_kpis_management.model.dto.authentication.AuthenticationResponse;

public interface AuthenticationService {

    AuthenticationResponse login(AuthenticationRequest request);
}
