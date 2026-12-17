package com.conectavalle.backend.common.search;

import java.util.Locale;

public final class TextPatterns {

    private TextPatterns() {
    }

    public static String contains(String raw) {

        String escaped = raw
                .toLowerCase(Locale.forLanguageTag("es"))
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");

        return "%" + escaped + "%";
    }
}
