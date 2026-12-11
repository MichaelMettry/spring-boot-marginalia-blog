package dev.marginalia.dto;

import java.util.UUID;

/** {@code postCount} counts published posts only. */
public record TagDto(UUID id, String name, long postCount) {
}
