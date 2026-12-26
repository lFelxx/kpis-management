package com.fcastro.backend_kpis_management.security;

import java.util.Set;

import org.springframework.core.MethodParameter;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import com.fcastro.backend_kpis_management.exceptions.BusinessException;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;

import lombok.RequiredArgsConstructor;

/**
 * Resuelve {@code @CurrentStore Long}: header X-Store-Id validado con StoreAccessService.
 * Sin header: la única tienda visible; ninguna → 403; varias → 400.
 */
@Component
@RequiredArgsConstructor
public class CurrentStoreArgumentResolver implements HandlerMethodArgumentResolver {

    public static final String HEADER = "X-Store-Id";

    private final StoreAccessService storeAccess;

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentStore.class) && Long.class.equals(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
            NativeWebRequest request, WebDataBinderFactory binderFactory) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserDetailsImpl user)) {
            throw new AccessDeniedException("Usuario no autenticado");
        }

        String header = request.getHeader(HEADER);
        if (header == null || header.isBlank()) {
            Set<Long> visible = storeAccess.visibleStoreIds(user);
            if (visible.isEmpty()) throw new AccessDeniedException("El usuario no tiene tiendas asignadas");
            if (visible.size() > 1) throw new BusinessException("Selecciona una tienda");
            return visible.iterator().next();
        }

        long storeId;
        try {
            storeId = Long.parseLong(header.trim());
        } catch (NumberFormatException e) {
            throw new BusinessException("El header " + HEADER + " debe ser un número");
        }
        storeAccess.requireStore(user, storeId);
        return storeId;
    }
}
