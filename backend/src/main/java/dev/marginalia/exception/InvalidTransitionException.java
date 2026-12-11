package dev.marginalia.exception;

import dev.marginalia.domain.PostStatus;
import dev.marginalia.domain.WorkflowAction;

import java.util.Locale;

/** The workflow has no rule for this action in the post's current status (HTTP 409). */
public class InvalidTransitionException extends ConflictException {

    public InvalidTransitionException(PostStatus from, WorkflowAction action) {
        super("You cannot " + words(action) + " a post that is " + words(from));
    }

    private static String words(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }
}
