package dev.marginalia.dto;

import dev.marginalia.domain.WorkflowAction;

import java.util.List;

/** What the current viewer may do with a post, computed by the server so the UI never guesses. */
public record PermissionsDto(boolean canEdit, boolean canDelete, boolean canViewActivity, List<WorkflowAction> actions) {
}
