package dev.marginalia.dto;

import java.util.List;

/** Stable JSON shape for paged lists, independent of Spring Data's Page serialization. */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
}
