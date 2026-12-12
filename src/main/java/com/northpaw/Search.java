package com.northpaw;

/**
 * Turns user text into a LIKE pattern, treating % and _ as ordinary characters.
 */
final class Search {
    static String pattern(String q) {
        if (q == null || q.isBlank())
            return null;
        String escaped = q.trim().toLowerCase().replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + escaped + "%";
    }

    private Search() {
    }
}
