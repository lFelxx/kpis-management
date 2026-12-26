package com.fcastro.backend_kpis_management.exceptions;

import org.springframework.security.access.AccessDeniedException;

/** La tienda pedida no es visible para el usuario. Extiende AccessDeniedException para no cambiar a quien ya la captura. */
public class StoreAccessDeniedException extends AccessDeniedException {

    /** Mensaje fijo: el frontend lo reconoce para olvidar la tienda elegida. */
    public static final String MESSAGE = "No tienes acceso a esta tienda";

    public StoreAccessDeniedException() {
        super(MESSAGE);
    }
}
