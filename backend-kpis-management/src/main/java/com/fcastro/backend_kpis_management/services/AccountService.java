package com.fcastro.backend_kpis_management.services;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fcastro.backend_kpis_management.exceptions.BusinessException;
import com.fcastro.backend_kpis_management.model.dto.user.ChangePasswordRequest;
import com.fcastro.backend_kpis_management.model.dto.user.UserResponse;
import com.fcastro.backend_kpis_management.model.entities.Zone;
import com.fcastro.backend_kpis_management.model.enums.EntityStatus;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;
import org.springframework.security.core.GrantedAuthority;
import com.fcastro.backend_kpis_management.model.entities.User;
import com.fcastro.backend_kpis_management.repositories.UserRepository;
import com.fcastro.backend_kpis_management.security.PasswordPolicy;

import lombok.RequiredArgsConstructor;

/** Acciones del usuario sobre su propia cuenta. */
@Service
@RequiredArgsConstructor
public class AccountService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /** Datos de /api/me, con las zonas a cargo del usuario. */
    @Transactional(readOnly = true)
    public UserResponse currentUser(UserDetailsImpl details) {
        User user = userRepository.findById(details.getId())
                .orElseThrow(() -> new BusinessException("Usuario no encontrado"));
        List<String> permissions = details.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        List<String> zoneNames = user.getStore() != null
                ? List.of(user.getStore().getZone().getName())
                : user.getZones().stream().filter(z -> z.getStatus() == EntityStatus.ACTIVE).map(Zone::getName).sorted().toList();
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getActive(), user.getRole(),
                permissions, Boolean.TRUE.equals(user.getMustChangePassword()), zoneNames);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("Usuario no encontrado"));
        if (!passwordEncoder.matches(req.currentPassword(), user.getPassword())) {
            throw new BusinessException("La contraseña actual no es correcta");
        }
        if (passwordEncoder.matches(req.newPassword(), user.getPassword())) {
            throw new BusinessException("La contraseña nueva debe ser distinta de la actual");
        }
        List<String> violations = PasswordPolicy.violations(req.newPassword(), user.getUsername());
        if (!violations.isEmpty()) throw new BusinessException(String.join(". ", violations));

        user.setPassword(passwordEncoder.encode(req.newPassword()));
        user.setMustChangePassword(false);
    }
}
