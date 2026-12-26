package com.fcastro.backend_kpis_management.model.dto.authentication;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

import com.fcastro.backend_kpis_management.model.enums.Role;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthenticationResponse {

    private String jwt;
    private String username;
    private String email;
    private Role role;
    private List<String> permissions;
    private boolean mustChangePassword;

}
