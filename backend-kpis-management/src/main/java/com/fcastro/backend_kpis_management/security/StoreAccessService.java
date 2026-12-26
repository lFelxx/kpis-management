package com.fcastro.backend_kpis_management.security;

import java.util.HashSet;
import java.util.Set;

import org.springframework.security.access.AccessDeniedException;
import com.fcastro.backend_kpis_management.exceptions.StoreAccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fcastro.backend_kpis_management.model.entities.User;
import com.fcastro.backend_kpis_management.model.entities.Zone;
import com.fcastro.backend_kpis_management.model.enums.EntityStatus;
import com.fcastro.backend_kpis_management.model.enums.Role;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;
import com.fcastro.backend_kpis_management.repositories.UserRepository;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;

import lombok.RequiredArgsConstructor;

/**
 * Única fuente de verdad del alcance por tienda (spec §6.4). La tienda/zonas del usuario se leen de la BD
 * en cada llamada (no del JWT), así un cambio de asignación aplica sin volver a iniciar sesión.
 * Solo cuentan las tiendas ACTIVE, para todos los roles.
 */
@Service
@RequiredArgsConstructor
public class StoreAccessService {

    private static final String VIEW_ALL = "VIEW_ALL_STORES";
    private static final String DATA_WRITE = "DATA_WRITE";

    private final StoreRepository storeRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public Set<Long> visibleStoreIds(UserDetailsImpl user) {
        if (hasAuthority(user, VIEW_ALL)) {
            return new HashSet<>(storeRepository.findIdsByStatus(EntityStatus.ACTIVE));
        }
        if (user.getRole() == Role.ZONE_COORDINATOR) {
            Set<Long> zoneIds = new HashSet<>();
            // Una zona desactivada desaparece para su coordinador, con todas sus tiendas
            for (Zone zone : userRepository.findById(user.getId()).map(User::getZones).orElse(Set.of())) {
                if (zone.getStatus() == EntityStatus.ACTIVE) zoneIds.add(zone.getId());
            }
            // Sin zonas no se consulta: un "in ()" vacío es inválido en algunos dialectos y el resultado es vacío igual.
            return zoneIds.isEmpty() ? Set.of()
                    : new HashSet<>(storeRepository.findIdsByStatusAndZoneIdIn(EntityStatus.ACTIVE, zoneIds));
        }
        if (user.getRole() == Role.STORE_ADMIN) {
            return userRepository.findById(user.getId())
                    .map(User::getStore)
                    .map(s -> s.getId())
                    .filter(id -> storeRepository.existsByIdAndStatus(id, EntityStatus.ACTIVE))
                    .map(Set::of)
                    .orElse(Set.of());
        }
        return Set.of();
    }

    @Transactional(readOnly = true)
    public void requireStore(UserDetailsImpl user, Long storeId) {
        if (storeId == null || !visibleStoreIds(user).contains(storeId)) {
            throw new StoreAccessDeniedException();
        }
    }

    @Transactional(readOnly = true)
    public void requireWrite(UserDetailsImpl user, Long storeId) {
        if (!hasAuthority(user, DATA_WRITE)) {
            throw new AccessDeniedException("El usuario no tiene permiso de escritura");
        }
        requireStore(user, storeId);
    }

    private static boolean hasAuthority(UserDetailsImpl user, String authority) {
        return user.getAuthorities().stream().anyMatch(a -> authority.equals(a.getAuthority()));
    }
}
