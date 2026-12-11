package dev.marginalia.domain;

import dev.marginalia.exception.ForbiddenTransitionException;
import dev.marginalia.exception.InvalidTransitionException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PostWorkflowTest {

    private static final Instant NOW = Instant.parse("2026-12-10T10:00:00Z");
    private static final UUID AUTHOR_ID = UUID.randomUUID();

    private final Viewer owner = new Viewer(AUTHOR_ID, Role.AUTHOR);
    private final Viewer otherAuthor = new Viewer(UUID.randomUUID(), Role.AUTHOR);
    private final Viewer editor = new Viewer(UUID.randomUUID(), Role.EDITOR);
    private final Viewer admin = new Viewer(UUID.randomUUID(), Role.ADMIN);
    private final Viewer ownerWhoIsEditor = new Viewer(AUTHOR_ID, Role.EDITOR);

    private PostStatus resolve(PostStatus from, WorkflowAction action, Viewer actor) {
        return PostWorkflow.resolve(from, action, actor, AUTHOR_ID, null, NOW);
    }

    @Test
    void authorSubmitsOwnDraftForReview() {
        assertThat(resolve(PostStatus.DRAFT, WorkflowAction.SUBMIT, owner)).isEqualTo(PostStatus.IN_REVIEW);
    }

    @Test
    void authorResubmitsAfterChangesWereRequested() {
        assertThat(resolve(PostStatus.CHANGES_REQUESTED, WorkflowAction.SUBMIT, owner)).isEqualTo(PostStatus.IN_REVIEW);
    }

    @Test
    void onlyTheOwnerCanSubmit() {
        assertThatThrownBy(() -> resolve(PostStatus.DRAFT, WorkflowAction.SUBMIT, otherAuthor))
                .isInstanceOf(ForbiddenTransitionException.class);
        assertThatThrownBy(() -> resolve(PostStatus.DRAFT, WorkflowAction.SUBMIT, editor))
                .isInstanceOf(ForbiddenTransitionException.class);
    }

    @Test
    void editorialStaffApproveSubmittedPosts() {
        assertThat(resolve(PostStatus.IN_REVIEW, WorkflowAction.APPROVE, editor)).isEqualTo(PostStatus.PUBLISHED);
        assertThat(resolve(PostStatus.IN_REVIEW, WorkflowAction.APPROVE, admin)).isEqualTo(PostStatus.PUBLISHED);
    }

    @Test
    void authorsCannotApproveTheirOwnWork() {
        assertThatThrownBy(() -> resolve(PostStatus.IN_REVIEW, WorkflowAction.APPROVE, owner))
                .isInstanceOf(ForbiddenTransitionException.class);
    }

    @Test
    void approvingWithAFutureDateSchedulesThePost() {
        Instant tomorrow = NOW.plus(Duration.ofDays(1));
        PostStatus result = PostWorkflow.resolve(PostStatus.IN_REVIEW, WorkflowAction.APPROVE, editor, AUTHOR_ID, tomorrow, NOW);
        assertThat(result).isEqualTo(PostStatus.SCHEDULED);
    }

    @Test
    void approvingWithADateInThePastPublishesImmediately() {
        Instant yesterday = NOW.minus(Duration.ofDays(1));
        PostStatus result = PostWorkflow.resolve(PostStatus.IN_REVIEW, WorkflowAction.APPROVE, editor, AUTHOR_ID, yesterday, NOW);
        assertThat(result).isEqualTo(PostStatus.PUBLISHED);
    }

    @Test
    void aPublishDateIsIgnoredByActionsThatDoNotPublish() {
        Instant tomorrow = NOW.plus(Duration.ofDays(1));
        PostStatus result = PostWorkflow.resolve(PostStatus.IN_REVIEW, WorkflowAction.REQUEST_CHANGES, editor, AUTHOR_ID, tomorrow, NOW);
        assertThat(result).isEqualTo(PostStatus.CHANGES_REQUESTED);
    }

    @Test
    void requestingChangesSendsThePostBackToTheAuthor() {
        assertThat(resolve(PostStatus.IN_REVIEW, WorkflowAction.REQUEST_CHANGES, editor)).isEqualTo(PostStatus.CHANGES_REQUESTED);
        assertThatThrownBy(() -> resolve(PostStatus.IN_REVIEW, WorkflowAction.REQUEST_CHANGES, owner))
                .isInstanceOf(ForbiddenTransitionException.class);
    }

    @Test
    void editorsPublishTheirOwnDraftsDirectly() {
        assertThat(resolve(PostStatus.DRAFT, WorkflowAction.PUBLISH, ownerWhoIsEditor)).isEqualTo(PostStatus.PUBLISHED);
        assertThat(resolve(PostStatus.CHANGES_REQUESTED, WorkflowAction.PUBLISH, ownerWhoIsEditor)).isEqualTo(PostStatus.PUBLISHED);
    }

    @Test
    void directPublishingCanBeScheduled() {
        Instant nextWeek = NOW.plus(Duration.ofDays(7));
        PostStatus result = PostWorkflow.resolve(PostStatus.DRAFT, WorkflowAction.PUBLISH, ownerWhoIsEditor, AUTHOR_ID, nextWeek, NOW);
        assertThat(result).isEqualTo(PostStatus.SCHEDULED);
    }

    @Test
    void editorsCannotBypassReviewForSomeoneElsesDraft() {
        assertThatThrownBy(() -> resolve(PostStatus.DRAFT, WorkflowAction.PUBLISH, editor))
                .isInstanceOf(ForbiddenTransitionException.class);
    }

    @Test
    void authorsCannotPublishWithoutReview() {
        assertThatThrownBy(() -> resolve(PostStatus.DRAFT, WorkflowAction.PUBLISH, owner))
                .isInstanceOf(ForbiddenTransitionException.class);
    }

    @Test
    void ownerCanWithdrawAPostFromReviewButNobodyElseCan() {
        assertThat(resolve(PostStatus.IN_REVIEW, WorkflowAction.WITHDRAW, owner)).isEqualTo(PostStatus.DRAFT);
        assertThatThrownBy(() -> resolve(PostStatus.IN_REVIEW, WorkflowAction.WITHDRAW, otherAuthor))
                .isInstanceOf(ForbiddenTransitionException.class);
        assertThatThrownBy(() -> resolve(PostStatus.IN_REVIEW, WorkflowAction.WITHDRAW, editor))
                .isInstanceOf(ForbiddenTransitionException.class);
    }

    @Test
    void editorsCanPullBackAScheduledPost() {
        assertThat(resolve(PostStatus.SCHEDULED, WorkflowAction.WITHDRAW, editor)).isEqualTo(PostStatus.DRAFT);
        assertThatThrownBy(() -> resolve(PostStatus.SCHEDULED, WorkflowAction.WITHDRAW, owner))
                .isInstanceOf(ForbiddenTransitionException.class);
    }

    @Test
    void editorsArchiveAndRestore() {
        assertThat(resolve(PostStatus.PUBLISHED, WorkflowAction.ARCHIVE, editor)).isEqualTo(PostStatus.ARCHIVED);
        assertThat(resolve(PostStatus.ARCHIVED, WorkflowAction.RESTORE, editor)).isEqualTo(PostStatus.DRAFT);
        assertThatThrownBy(() -> resolve(PostStatus.PUBLISHED, WorkflowAction.ARCHIVE, owner))
                .isInstanceOf(ForbiddenTransitionException.class);
    }

    @Test
    void actionsThatDoNotApplyToTheCurrentStatusAreRejected() {
        assertThatThrownBy(() -> resolve(PostStatus.PUBLISHED, WorkflowAction.SUBMIT, owner))
                .isInstanceOf(InvalidTransitionException.class)
                .hasMessageContaining("submit")
                .hasMessageContaining("published");
        assertThatThrownBy(() -> resolve(PostStatus.DRAFT, WorkflowAction.APPROVE, editor))
                .isInstanceOf(InvalidTransitionException.class);
        assertThatThrownBy(() -> resolve(PostStatus.ARCHIVED, WorkflowAction.PUBLISH, ownerWhoIsEditor))
                .isInstanceOf(InvalidTransitionException.class);
    }

    @Test
    void anonymousVisitorsCanDoNothing() {
        assertThatThrownBy(() -> resolve(PostStatus.DRAFT, WorkflowAction.SUBMIT, Viewer.anonymous()))
                .isInstanceOf(ForbiddenTransitionException.class);
    }

    @Test
    void allowedActionsReflectRoleOwnershipAndStatus() {
        assertThat(PostWorkflow.allowedActions(PostStatus.DRAFT, owner, AUTHOR_ID))
                .containsExactlyInAnyOrder(WorkflowAction.SUBMIT);
        assertThat(PostWorkflow.allowedActions(PostStatus.DRAFT, ownerWhoIsEditor, AUTHOR_ID))
                .containsExactlyInAnyOrder(WorkflowAction.SUBMIT, WorkflowAction.PUBLISH);
        assertThat(PostWorkflow.allowedActions(PostStatus.IN_REVIEW, owner, AUTHOR_ID))
                .containsExactlyInAnyOrder(WorkflowAction.WITHDRAW);
        assertThat(PostWorkflow.allowedActions(PostStatus.IN_REVIEW, editor, AUTHOR_ID))
                .containsExactlyInAnyOrder(WorkflowAction.APPROVE, WorkflowAction.REQUEST_CHANGES);
        assertThat(PostWorkflow.allowedActions(PostStatus.PUBLISHED, editor, AUTHOR_ID))
                .containsExactlyInAnyOrder(WorkflowAction.ARCHIVE);
        assertThat(PostWorkflow.allowedActions(PostStatus.PUBLISHED, owner, AUTHOR_ID)).isEmpty();
    }

    /** The UI is driven by allowedActions and the API by resolve; this keeps the two from ever drifting apart. */
    @Test
    void allowedActionsAreExactlyTheActionsThatResolveAccepts() {
        Viewer[] viewers = {Viewer.anonymous(), owner, otherAuthor, editor, admin, ownerWhoIsEditor};
        for (PostStatus status : PostStatus.values()) {
            for (Viewer viewer : viewers) {
                Set<WorkflowAction> allowed = PostWorkflow.allowedActions(status, viewer, AUTHOR_ID);
                for (WorkflowAction action : WorkflowAction.values()) {
                    boolean accepted;
                    try {
                        PostWorkflow.resolve(status, action, viewer, AUTHOR_ID, null, NOW);
                        accepted = true;
                    } catch (InvalidTransitionException | ForbiddenTransitionException e) {
                        accepted = false;
                    }
                    assertThat(allowed.contains(action))
                            .as("%s by %s on %s", action, viewer.role(), status)
                            .isEqualTo(accepted);
                }
            }
        }
    }
}
