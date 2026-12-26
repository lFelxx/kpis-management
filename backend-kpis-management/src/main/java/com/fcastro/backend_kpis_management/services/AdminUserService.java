package com.fcastro.backend_kpis_management.services;

import static com.fcastro.backend_kpis_management.services.StoreCatalogService.conflictIf;
import static com.fcastro.backend_kpis_management.services.StoreCatalogService.taken;

import java.security.SecureRandom;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fcastro.backend_kpis_management.exceptions.BusinessException;
import com.fcastro.backend_kpis_management.exceptions.ResourceNotFoundException;
import com.fcastro.backend_kpis_management.model.dto.admin.AdminUserRequest;
import com.fcastro.backend_kpis_management.model.dto.admin.AdminUserResponse;
import com.fcastro.backend_kpis_management.model.dto.admin.PasswordResetResponse;
import com.fcastro.backend_kpis_management.model.entities.Store;
import com.fcastro.backend_kpis_management.model.entities.User;
import com.fcastro.backend_kpis_management.model.entities.Zone;
import com.fcastro.backend_kpis_management.model.enums.Role;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;
import com.fcastro.backend_kpis_management.repositories.UserRepository;
import com.fcastro.backend_kpis_management.repositories.ZoneRepository;
import com.fcastro.backend_kpis_management.security.RolePermissions;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;

import lombok.RequiredArgsConstructor;

/**
 * CRUD de usuarios (§7.3, STORES_MANAGE). Reglas: nadie crea, edita, resetea ni desactiva a un usuario cuyo rol
 * (actual o pedido) tenga permisos que él no tiene, y solo PLATFORM_ADMIN toca a PLATFORM_ADMIN.
 * Borrar = active=false. La contraseña nunca sale en una respuesta, salvo la temporal del reseteo.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class AdminUserService {

    private static final String TEMP_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final int TEMP_LENGTH = 14;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final StoreRepository storeRepository;
    private final ZoneRepository zoneRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<AdminUserResponse> list() {
        return userRepository.findAll(Sort.by("username")).stream().map(AdminUserResponse::of).toList();
    }

    public AdminUserResponse create(UserDetailsImpl caller, AdminUserRequest req) {
        requireCanManage(caller, req.role());
        if (req.password() == null) throw new BusinessException("password: es requerido");
        User user = new User();
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setMustChangePassword(true); // la eligió el admin: el usuario la cambia al entrar
        user.setActive(true); // apply() lo sobrescribe si el request trae active
        return AdminUserResponse.of(apply(user, req));
    }

    public AdminUserResponse update(UserDetailsImpl caller, Long id, AdminUserRequest req) {
        User user = managed(caller, id);
        requireCanManage(caller, req.role());
        if (isSelf(caller, id) && (req.role() != user.getRole() || Boolean.FALSE.equals(req.active()))) {
            throw new BusinessException("No puedes cambiar tu propio rol ni desactivarte");
        }
        return AdminUserResponse.of(apply(user, req));
    }

    public void delete(UserDetailsImpl caller, Long id) {
        User user = managed(caller, id);
        if (isSelf(caller, id)) throw new BusinessException("No puedes desactivarte a ti mismo");
        user.setActive(false);
    }

    public PasswordResetResponse resetPassword(UserDetailsImpl caller, Long id) {
        User user = managed(caller, id);
        StringBuilder temp = new StringBuilder(TEMP_LENGTH);
        for (int i = 0; i < TEMP_LENGTH; i++) temp.append(TEMP_ALPHABET.charAt(RANDOM.nextInt(TEMP_ALPHABET.length())));
        user.setPassword(passwordEncoder.encode(temp));
        user.setMustChangePassword(true);
        return new PasswordResetResponse(temp.toString());
    }

    /** Valida todo y luego copia los campos; tienda y zonas solo para los roles que las usan. */
    private User apply(User user, AdminUserRequest req) {
        String username = req.username().trim();
        String email = req.email().trim();
        conflictIf(taken(userRepository.findByUsername(username), user.getId(), User::getId), "El nombre de usuario ya está en uso");
        conflictIf(taken(userRepository.findByEmail(email), user.getId(), User::getId), "El email ya está registrado");

        boolean needsStore = req.role() == Role.STORE_ADMIN || req.role() == Role.ADVISER;
        if (needsStore && req.storeId() == null) throw new BusinessException("storeId: es requerido para " + req.role());
        Store store = needsStore ? storeRepository.findById(req.storeId())
                .orElseThrow(() -> new BusinessException("Tienda inexistente: " + req.storeId())) : null;

        Set<Zone> zones = new HashSet<>();
        if (req.role() == Role.ZONE_COORDINATOR) {
            Set<Long> ids = req.zoneIds() == null ? Set.of() : new HashSet<>(req.zoneIds());
            if (ids.isEmpty()) throw new BusinessException("zoneIds: un coordinador necesita al menos una zona");
            zones.addAll(zoneRepository.findAllById(ids));
            if (zones.size() != ids.size()) throw new BusinessException("zoneIds: alguna zona no existe");
        }

        user.setUsername(username);
        user.setEmail(email);
        user.setRole(req.role());
        user.setStore(store);
        user.getZones().clear();
        user.getZones().addAll(zones);
        if (req.active() != null) user.setActive(req.active());
        return userRepository.save(user);
    }

    /** Busca el usuario objetivo y exige que el llamante pueda gestionar su rol actual. */
    private User managed(UserDetailsImpl caller, Long id) {
        User user = userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + id));
        requireCanManage(caller, user.getRole());
        return user;
    }

    /** Anti-escalada: los permisos del rol deben ser un subconjunto de los del llamante (según su token). */
    private static void requireCanManage(UserDetailsImpl caller, Role role) {
        Set<String> own = caller.getAuthorities().stream().map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
        boolean exceeds = RolePermissions.of(role).stream().anyMatch(p -> !own.contains(p.name()));
        if (exceeds || (role == Role.PLATFORM_ADMIN && caller.getRole() != Role.PLATFORM_ADMIN)) {
            throw new AccessDeniedException("No puedes gestionar usuarios con el rol " + role);
        }
    }

    private static boolean isSelf(UserDetailsImpl caller, Long id) {
        return Objects.equals(caller.getId(), id);
    }
}
