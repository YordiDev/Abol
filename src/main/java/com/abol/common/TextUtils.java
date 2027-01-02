package com.abol.common;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class TextUtils {

    private static final DateTimeFormatter SHORT_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    private TextUtils() {
    }

    public static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    public static String safeOrFallback(String value, String fallback) {
        String trimmed = safe(value);
        return trimmed.isEmpty() ? fallback : trimmed;
    }

    public static String extractInitials(String name, String fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        String[] parts = name.trim().split("\\s+");
        StringBuilder initials = new StringBuilder();

        if (parts.length > 0 && !parts[0].isBlank()) {
            initials.append(parts[0].charAt(0));
        }
        if (parts.length > 1 && !parts[parts.length - 1].isBlank()) {
            initials.append(parts[parts.length - 1].charAt(0));
        }

        return initials.length() == 0
                ? fallback
                : initials.toString().toUpperCase();
    }

    public static String formatDate(LocalDate date) {
        return date == null ? "-" : date.format(SHORT_DATE_FORMATTER);
    }

    public static List<String> splitCommaValues(String raw) {
        List<String> values = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return values;
        }
        for (String part : raw.split("[,;\\r\\n]+")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                values.add(trimmed);
            }
        }
        return values;
    }

    public static Set<String> splitKeywords(String raw) {
        Set<String> tokens = new LinkedHashSet<>();
        if (raw == null || raw.isBlank()) {
            return tokens;
        }
        for (String part : raw.split("[,;/\\s]+")) {
            String token = part.trim().toLowerCase(Locale.ROOT);
            if (token.length() >= 2) {
                tokens.add(token);
            }
        }
        return tokens;
    }

    public static boolean containsIgnoreCase(Collection<String> values, String target) {
        if (values == null || target == null || target.isBlank()) {
            return false;
        }
        String needle = target.trim();
        for (String value : values) {
            if (value != null && value.trim().equalsIgnoreCase(needle)) {
                return true;
            }
        }
        return false;
    }
}
