package com.fcastro.backend_kpis_management.services.impl;

import java.util.List;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import com.fcastro.backend_kpis_management.model.dto.authentication.AuthenticationRequest;
import com.fcastro.backend_kpis_management.model.dto.authentication.AuthenticationResponse;
import com.fcastro.backend_kpis_management.services.AuthenticationService;
import com.fcastro.backend_kpis_management.util.JwtUtils;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthenticationServiceImpl implements AuthenticationService {
    
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;


    @Override
    public AuthenticationResponse login(AuthenticationRequest request) {
        Authentication auth = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(
                request.getUsername(),
                request.getPassword()
            )
        );

        var userDetails = (UserDetailsImpl) auth.getPrincipal();
        String jwt = jwtUtils.genereteToken(userDetails);

        List<String> permissions = userDetails.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .toList();

        return new AuthenticationResponse(jwt, userDetails.getUsername(), userDetails.getEmail(),
                userDetails.getRole(), permissions, userDetails.isMustChangePassword());
    }
}
