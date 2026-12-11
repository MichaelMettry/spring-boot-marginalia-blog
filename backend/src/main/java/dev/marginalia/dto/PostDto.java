package dev.marginalia.dto;

import dev.marginalia.domain.PostStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PostDto(
        UUID id,
        String title,
        String content,
        PostStatus status,
        int readingTime,
        AuthorDto author,
        RefDto category,
        List<RefDto> tags,
        Instant createdAt,
        Instant updatedAt,
        Instant publishedAt,
        Instant scheduledFor,
        long version,
        PermissionsDto permissions) {
}
