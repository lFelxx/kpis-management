package com.fcastro.backend_kpis_management.security;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reglas para una contraseña elegida por el usuario. El frontend muestra las mismas
 * reglas en vivo (core/domain/auth/passwordPolicy.ts): si cambias una, cambia la otra.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 10;
    /** BCrypt ignora lo que pase de 72 bytes: más largo daría una falsa sensación de seguridad. */
    public static final int MAX_BYTES = 72;

    private PasswordPolicy() {}

    /** Devuelve los incumplimientos en lenguaje de usuario; vacío si es válida. */
    public static List<String> violations(String password, String username) {
        List<String> out = new ArrayList<>();
        if (password == null) password = "";
        if (password.length() < MIN_LENGTH) out.add("Debe tener al menos " + MIN_LENGTH + " caracteres");
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) out.add("No puede pasar de " + MAX_BYTES + " bytes");
        if (!password.chars().anyMatch(Character::isUpperCase)) out.add("Debe incluir una mayúscula");
        if (!password.chars().anyMatch(Character::isLowerCase)) out.add("Debe incluir una minúscula");
        if (!password.chars().anyMatch(Character::isDigit)) out.add("Debe incluir un número");
        if (password.isBlank() || !password.strip().equals(password)) out.add("No puede empezar ni terminar con espacios");
        if (username != null && !username.isBlank()
                && password.toLowerCase(Locale.ROOT).contains(username.toLowerCase(Locale.ROOT))) {
            out.add("No puede contener tu nombre de usuario");
        }
        return out;
    }
}
