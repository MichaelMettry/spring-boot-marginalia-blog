package dev.marginalia.exception;

import dev.marginalia.domain.WorkflowAction;

import java.util.Locale;

/** The action exists for this status, but the caller's role/ownership does not permit it (HTTP 403). */
public class ForbiddenTransitionException extends ForbiddenOperationException {

    public ForbiddenTransitionException(WorkflowAction action) {
        super("You are not allowed to " + action.name().toLowerCase(Locale.ROOT).replace('_', ' ') + " this post");
    }
}
