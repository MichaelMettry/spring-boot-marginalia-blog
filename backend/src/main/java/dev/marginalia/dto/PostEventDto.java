package dev.marginalia.dto;

import dev.marginalia.domain.PostStatus;
import dev.marginalia.domain.WorkflowAction;

import java.time.Instant;
import java.util.UUID;

/** {@code actor} is null when the system acted (for example scheduled publishing). */
public record PostEventDto(
        UUID id,
        WorkflowAction action,
        PostStatus fromStatus,
        PostStatus toStatus,
        AuthorDto actor,
        String comment,
        Instant createdAt) {
}
