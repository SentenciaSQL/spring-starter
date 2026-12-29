package com.example.boilerplate.common.util;

import java.util.Locale;

public final class Texts {

    private Texts() {
    }

    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    public static String truncate(String value, int maxLength) {
        return value == null || value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    public static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
