package dev.marginalia.domain;

/** Things a person can do to move a post through its lifecycle. */
public enum WorkflowAction {
    SUBMIT,
    WITHDRAW,
    APPROVE,
    REQUEST_CHANGES,
    PUBLISH,
    ARCHIVE,
    RESTORE;

    /** Rejecting work without saying why is not useful to the author. */
    public boolean requiresComment() {
        return this == REQUEST_CHANGES;
    }

    /** Only actions that make a post public can be scheduled for later. */
    public boolean mayCarryPublishDate() {
        return this == APPROVE || this == PUBLISH;
    }
}
