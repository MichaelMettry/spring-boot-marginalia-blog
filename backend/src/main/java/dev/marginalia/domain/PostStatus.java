package dev.marginalia.domain;

/** Lifecycle of a post. Transitions are defined in {@link PostWorkflow}. */
public enum PostStatus {
    DRAFT,
    IN_REVIEW,
    CHANGES_REQUESTED,
    SCHEDULED,
    PUBLISHED,
    ARCHIVED;

    /** States in which the original author may still change the content. */
    public boolean isAuthorEditable() {
        return this == DRAFT || this == CHANGES_REQUESTED;
    }
}
