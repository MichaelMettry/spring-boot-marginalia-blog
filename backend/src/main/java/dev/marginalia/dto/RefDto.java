package dev.marginalia.dto;

import java.util.UUID;

/** Id and name of a category or tag, as embedded in a post. */
public record RefDto(UUID id, String name) {
}
