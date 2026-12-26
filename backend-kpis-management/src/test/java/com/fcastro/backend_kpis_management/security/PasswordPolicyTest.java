package com.fcastro.backend_kpis_management.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PasswordPolicyTest {

    @Test
    void valida() {
        assertThat(PasswordPolicy.violations("Nueva-Clave-2026", "ana")).isEmpty();
    }

    @Test
    void cadaReglaReportaSuMotivo() {
        assertThat(PasswordPolicy.violations("Ab1", "ana")).anyMatch(v -> v.contains("10 caracteres"));
        assertThat(PasswordPolicy.violations("sinmayuscula1", "ana")).containsExactly("Debe incluir una mayúscula");
        assertThat(PasswordPolicy.violations("SINMINUSCULA1", "ana")).containsExactly("Debe incluir una minúscula");
        assertThat(PasswordPolicy.violations("SinNumeroAqui", "ana")).containsExactly("Debe incluir un número");
        assertThat(PasswordPolicy.violations(" Espacio123a", "ana")).containsExactly("No puede empezar ni terminar con espacios");
        assertThat(PasswordPolicy.violations("xxANAxx12345b", "ana")).containsExactly("No puede contener tu nombre de usuario");
        assertThat(PasswordPolicy.violations("Aa1" + "x".repeat(70), "ana")).containsExactly("No puede pasar de 72 bytes");
        assertThat(PasswordPolicy.violations(null, "ana")).isNotEmpty();
    }
}
