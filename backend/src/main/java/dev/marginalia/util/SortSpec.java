package dev.marginalia.util;

import java.util.Set;
import java.util.TreeSet;

/** A validated {@code property,direction} sort parameter such as {@code publishedAt,desc}. */
public record SortSpec(String property, boolean ascending) {

    public static SortSpec parse(String raw, Set<String> allowedProperties, SortSpec fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        String[] parts = raw.split(",", 2);
        String property = parts[0].trim();
        if (!allowedProperties.contains(property)) {
            throw new IllegalArgumentException(
                    "Cannot sort by '" + property + "'. Allowed: " + String.join(", ", new TreeSet<>(allowedProperties)));
        }
        boolean ascending = true;
        if (parts.length == 2) {
            String direction = parts[1].trim();
            if ("desc".equalsIgnoreCase(direction)) {
                ascending = false;
            } else if (!"asc".equalsIgnoreCase(direction)) {
                throw new IllegalArgumentException("Sort direction must be 'asc' or 'desc'");
            }
        }
        return new SortSpec(property, ascending);
    }
}
