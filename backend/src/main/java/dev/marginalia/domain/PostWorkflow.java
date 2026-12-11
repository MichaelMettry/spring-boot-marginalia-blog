package dev.marginalia.domain;

import dev.marginalia.exception.ForbiddenTransitionException;
import dev.marginalia.exception.InvalidTransitionException;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The editorial state machine, kept free of Spring and JPA so the rules can be read and tested in isolation.
 *
 * <pre>
 * DRAFT ──submit──▶ IN_REVIEW ──approve──▶ PUBLISHED ──archive──▶ ARCHIVED ──restore──▶ DRAFT
 *   ▲                  │  │                    ▲
 *   └───withdraw───────┘  └─request changes─▶ CHANGES_REQUESTED ──submit──▶ IN_REVIEW
 * </pre>
 *
 * Editors and admins may also publish their own drafts directly. Approving or publishing with a future
 * date lands in SCHEDULED instead, and a scheduler publishes it when the time comes.
 */
public final class PostWorkflow {

    @FunctionalInterface
    private interface Who {
        boolean permits(boolean owner, boolean editorial);
    }

    private static final Who OWNER = (owner, editorial) -> owner;
    private static final Who EDITORIAL = (owner, editorial) -> editorial;
    private static final Who EDITORIAL_OWNER = (owner, editorial) -> owner && editorial;

    private record Rule(PostStatus from, WorkflowAction action, PostStatus to, Who who) {
    }

    private static final List<Rule> RULES = List.of(
            new Rule(PostStatus.DRAFT, WorkflowAction.SUBMIT, PostStatus.IN_REVIEW, OWNER),
            new Rule(PostStatus.CHANGES_REQUESTED, WorkflowAction.SUBMIT, PostStatus.IN_REVIEW, OWNER),
            new Rule(PostStatus.IN_REVIEW, WorkflowAction.WITHDRAW, PostStatus.DRAFT, OWNER),
            new Rule(PostStatus.SCHEDULED, WorkflowAction.WITHDRAW, PostStatus.DRAFT, EDITORIAL),
            new Rule(PostStatus.IN_REVIEW, WorkflowAction.APPROVE, PostStatus.PUBLISHED, EDITORIAL),
            new Rule(PostStatus.IN_REVIEW, WorkflowAction.REQUEST_CHANGES, PostStatus.CHANGES_REQUESTED, EDITORIAL),
            new Rule(PostStatus.DRAFT, WorkflowAction.PUBLISH, PostStatus.PUBLISHED, EDITORIAL_OWNER),
            new Rule(PostStatus.CHANGES_REQUESTED, WorkflowAction.PUBLISH, PostStatus.PUBLISHED, EDITORIAL_OWNER),
            new Rule(PostStatus.PUBLISHED, WorkflowAction.ARCHIVE, PostStatus.ARCHIVED, EDITORIAL),
            new Rule(PostStatus.ARCHIVED, WorkflowAction.RESTORE, PostStatus.DRAFT, EDITORIAL)
    );

    private PostWorkflow() {
    }

    /**
     * Works out the status a post ends up in, or explains why it cannot.
     *
     * @param publishAt optional publication time, only meaningful for actions that publish
     * @throws InvalidTransitionException   if no rule exists for {@code action} in status {@code from}
     * @throws ForbiddenTransitionException if a rule exists but {@code actor} may not use it
     */
    public static PostStatus resolve(PostStatus from, WorkflowAction action, Viewer actor, UUID authorId,
                                     Instant publishAt, Instant now) {
        Rule rule = findRule(from, action);
        if (rule == null) {
            throw new InvalidTransitionException(from, action);
        }
        if (!rule.who().permits(actor.owns(authorId), actor.isEditorial())) {
            throw new ForbiddenTransitionException(action);
        }
        boolean scheduledForLater = action.mayCarryPublishDate() && publishAt != null && publishAt.isAfter(now);
        return scheduledForLater ? PostStatus.SCHEDULED : rule.to();
    }

    /** Every action this actor could take on a post in this status; used to drive the UI and to guard the API. */
    public static Set<WorkflowAction> allowedActions(PostStatus status, Viewer actor, UUID authorId) {
        Set<WorkflowAction> allowed = EnumSet.noneOf(WorkflowAction.class);
        boolean owner = actor.owns(authorId);
        boolean editorial = actor.isEditorial();
        for (Rule rule : RULES) {
            if (rule.from() == status && rule.who().permits(owner, editorial)) {
                allowed.add(rule.action());
            }
        }
        return allowed;
    }

    private static Rule findRule(PostStatus from, WorkflowAction action) {
        for (Rule rule : RULES) {
            if (rule.from() == from && rule.action() == action) {
                return rule;
            }
        }
        return null;
    }
}
