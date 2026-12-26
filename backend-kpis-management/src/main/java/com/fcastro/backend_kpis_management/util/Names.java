package com.fcastro.backend_kpis_management.util;

import java.text.Normalizer;

public final class Names {

    private Names() {}

    /** Mayúsculas, sin tildes ni caracteres no ASCII, sin espacios en los extremos. */
    public static String normalize(String value) {
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFD);
        return decomposed.replaceAll("[^\\p{ASCII}]", "").toUpperCase().trim();
    }
}
