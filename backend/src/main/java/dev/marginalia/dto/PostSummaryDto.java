package dev.marginalia.dto;

import dev.marginalia.domain.PostStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** A post as shown in lists: an excerpt instead of the full content. */
public record PostSummaryDto(
        UUID id,
        String title,
        String excerpt,
        PostStatus status,
        int readingTime,
        AuthorDto author,
        RefDto category,
        List<RefDto> tags,
        Instant createdAt,
        Instant publishedAt) {
}
