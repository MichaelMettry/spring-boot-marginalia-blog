# Editorial workflow

The workflow is implemented by [`PostWorkflow`](../backend/src/main/java/dev/marginalia/domain/PostWorkflow.java), a
small class with no Spring or database dependencies. It is a list of rules of the form *"from this status, this action
leads to that status, if the actor passes this check"*. Everything else (the API, the UI buttons, the tests) is derived
from that list.

## Statuses

| Status | Meaning | Visible to |
|---|---|---|
| `DRAFT` | Being written | author, editors |
| `IN_REVIEW` | Submitted, waiting for an editor | author, editors |
| `CHANGES_REQUESTED` | An editor asked for changes | author, editors |
| `SCHEDULED` | Approved, will go live at a set time | author, editors |
| `PUBLISHED` | Public | everyone |
| `ARCHIVED` | Taken down but kept | author, editors |

## Actions

| Action | From | To | Who may do it |
|---|---|---|---|
| `SUBMIT` | `DRAFT`, `CHANGES_REQUESTED` | `IN_REVIEW` | the post's author |
| `WITHDRAW` | `IN_REVIEW` | `DRAFT` | the post's author |
| `WITHDRAW` | `SCHEDULED` | `DRAFT` | editor, admin |
| `APPROVE` | `IN_REVIEW` | `PUBLISHED` (or `SCHEDULED`) | editor, admin |
| `REQUEST_CHANGES` | `IN_REVIEW` | `CHANGES_REQUESTED` | editor, admin (a comment is required) |
| `PUBLISH` | `DRAFT`, `CHANGES_REQUESTED` | `PUBLISHED` (or `SCHEDULED`) | the author, if also editor or admin |
| `ARCHIVE` | `PUBLISHED` | `ARCHIVED` | editor, admin |
| `RESTORE` | `ARCHIVED` | `DRAFT` | editor, admin |

`APPROVE` and `PUBLISH` accept an optional `publishAt`. A time in the future moves the post to `SCHEDULED`; a scheduler
(`ScheduledPublisher`, once a minute) publishes it when the time arrives and records the event with no actor.

Two deliberate consequences:

- An author can never publish their own work. An editor cannot skip review of **someone else's** draft: they can only
  review what has been submitted.
- Editors and admins can publish their own drafts directly, which is how a one-person blog stays practical.

## Who may edit, delete and view

Decided by [`PostAccessPolicy`](../backend/src/main/java/dev/marginalia/domain/PostAccessPolicy.java).

| | Author | Editor | Admin |
|---|---|---|---|
| View a non-public post | own posts | any | any |
| Edit content | own posts in `DRAFT` or `CHANGES_REQUESTED` | own posts (until archived); others' posts in `IN_REVIEW`, `SCHEDULED`, `PUBLISHED` | same as editor |
| Delete | own posts in `DRAFT` or `CHANGES_REQUESTED` | `ARCHIVED` posts, and their own drafts | anything |

Posts that a viewer may not see produce `404 Not Found`, not `403`, so the existence of a draft is not revealed.

## One source of truth

The API returns, with every post, a `permissions` object (`canEdit`, `canDelete`, `canViewActivity` and the list of
allowed `actions`) computed from the same two classes the server enforces. The UI renders those and nothing else, so it
cannot offer a button the server would refuse. A unit test enforces that `allowedActions(...)` and `resolve(...)` agree
for every combination of status, action and role.
