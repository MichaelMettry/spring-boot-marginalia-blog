package dev.marginalia.dto;

import java.util.UUID;

/** {@code postCount} counts published posts only. */
public record CategoryDto(UUID id, String name, long postCount) {
}
