package com.company.accessauditor.common.util;

import java.util.Locale;

/**
 * Builds SQL LIKE patterns from user input. Wildcards typed by the user are escaped, so they match
 * literally. Use together with {@link #ESCAPE_CHARACTER}.
 */
public final class LikePatterns {

    public static final char ESCAPE_CHARACTER = '\\';

    private LikePatterns() {
    }

    /**
     * Returns a lower-case "contains" pattern for comparison with a lower-cased column.
     */
    public static String containsIgnoreCase(String fragment) {
        String escaped = fragment.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
