package dev.marginalia.dto;

import dev.marginalia.domain.WorkflowAction;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/** Asks the workflow to move a post; {@code publishAt} is only used by APPROVE and PUBLISH. */
public record TransitionRequest(
        @NotNull WorkflowAction action,
        @Size(max = 2000, message = "Comments can be at most {max} characters") String comment,
        Instant publishAt) {
}
