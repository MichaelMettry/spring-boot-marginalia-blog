# Marginalia

A multi-author publishing platform with roles and an editorial workflow. Authors write, editors review, and nothing
goes public until someone else has read it. Built with Spring Boot, PostgreSQL and React.

![CI](https://github.com/MichaelMettry/spring-boot-marginalia-blog/actions/workflows/ci.yml/badge.svg)

> **Origin.** This project started from the [Devtiro blog app tutorial](https://youtu.be/Gd6AQsthXNY), a single-user
> blog (MIT licensed). Everything listed under [What this adds to the tutorial](#what-this-adds-to-the-tutorial) is new
> work on top of it; see [NOTICE.md](NOTICE.md) for attribution.

![The home page](docs/images/home.png)

## Features

- **Roles.** Anyone can register as an *author*. *Editors* review and publish. *Admins* also manage users and roles.
- **Editorial workflow.** `Draft → In review → Published`, with change requests, withdrawals, archiving and restoring.
  The rules live in one small, framework-free state machine ([`PostWorkflow`](backend/src/main/java/dev/marginalia/domain/PostWorkflow.java)).
- **Review conversation and audit trail.** Every transition is recorded with who did it, when, and an optional comment.
  Reviewer feedback is shown as a margin note next to the post's history.
- **Scheduled publishing.** Approve or publish with a future date and a scheduler makes the post public at that time.
- **Safe concurrent editing.** Optimistic locking: if two people edit the same post, the second save is rejected
  with a clear message instead of silently overwriting the first.
- **Authorization that cannot be bypassed from the UI.** Who may view, edit, delete or move a post is decided on the
  server ([`PostAccessPolicy`](backend/src/main/java/dev/marginalia/domain/PostAccessPolicy.java)); the UI only renders the
  actions the server says are allowed. Posts you may not see answer `404`, exactly like posts that do not exist.
- **Rich-text editor** (headings, lists, quotes, code blocks, links). Content is sanitized with an allow-list on the
  server and again in the browser before it is rendered.
- **Fast listings.** Server-side pagination, whitelisted sorting, category and tag filters kept in the URL, excerpts
  instead of full bodies, and batch fetching to avoid one query per row.
- **Operational basics.** Flyway migrations, validated configuration that fails fast, Docker images, a health endpoint,
  CI, Dependabot.

| | |
|---|---|
| ![A post in review](docs/images/post-in-review.png) | ![The review queue](docs/images/review-queue.png) |
| *A post in review, as an editor sees it: only the actions this user may take, and the review history.* | *The review queue, oldest submission first.* |

<sub>Screenshots use sample content.</sub>

## The editorial workflow

```mermaid
stateDiagram-v2
    [*] --> DRAFT: author creates
    DRAFT --> IN_REVIEW: author submits
    CHANGES_REQUESTED --> IN_REVIEW: author resubmits
    IN_REVIEW --> DRAFT: author withdraws
    IN_REVIEW --> PUBLISHED: editor approves
    IN_REVIEW --> SCHEDULED: editor approves for a later date
    IN_REVIEW --> CHANGES_REQUESTED: editor requests changes
    DRAFT --> PUBLISHED: editor publishes own draft
    CHANGES_REQUESTED --> PUBLISHED: editor publishes own post
    SCHEDULED --> PUBLISHED: scheduler, at the chosen time
    SCHEDULED --> DRAFT: editor pulls it back
    PUBLISHED --> ARCHIVED: editor archives
    ARCHIVED --> DRAFT: editor restores
```

The full rules (who may do what, in which state) are in [docs/workflow.md](docs/workflow.md).

## Architecture

```mermaid
flowchart LR
    Browser["React app<br/>Vite, NextUI, Tiptap"] -->|"/api/v1 + JWT"| Nginx["nginx<br/>static files and proxy"]
    Nginx --> Filter["JWT filter"]
    Filter --> Controllers
    Controllers --> Services
    Services --> Rules["Domain rules<br/>PostWorkflow, PostAccessPolicy"]
    Services --> Repos["Spring Data JPA"]
    Repos --> DB[("PostgreSQL<br/>schema by Flyway")]
```

More detail, including the data model and the reasoning behind the main design decisions, is in
[docs/architecture.md](docs/architecture.md).

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3.4, Spring Security (stateless JWT), Spring Data JPA / Hibernate |
| Database | PostgreSQL 16, Flyway migrations |
| Frontend | React 18, TypeScript, Vite, NextUI, Tailwind CSS, Tiptap editor, React Router |
| Tests | JUnit 5, AssertJ, Mockito, Spring MVC test, Testcontainers; Vitest and Testing Library |
| Delivery | Docker (multi-stage images), Docker Compose, GitHub Actions |

## Getting started

### Run everything in Docker

```bash
cp .env.example .env        # then set JWT_SECRET (32+ characters), ADMIN_EMAIL and ADMIN_PASSWORD
docker compose --profile full up --build
```

Open http://localhost:8081 and sign in with the admin account from `.env`.

### Run from source (development)

```bash
docker compose up -d db                  # PostgreSQL on :5432
cd backend && ./mvnw spring-boot:run     # API on :8080, "dev" profile
cd frontend && npm ci && npm run dev     # UI on :5173, proxies /api to :8080
```

The `dev` profile creates an admin account for you: `admin@marginalia.local` / `ChangeMe123!`. Those credentials and
the development JWT secret exist **only** in `application-dev.yml`; the `prod` profile (used by the Docker image) has no
defaults and refuses to start without `JWT_SECRET`.

Try the workflow: register a second account (an author), write a post and submit it, then sign in as the admin,
open the **Review queue** and approve it, or ask for changes.

### Configuration

| Variable | Purpose |
|---|---|
| `JWT_SECRET` | Signs access tokens. Required in production, at least 32 characters |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | PostgreSQL connection (defaults match `docker-compose.yml`) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Optional first admin, created on startup if missing |

## API at a glance

All endpoints are under `/api/v1`. Errors always have the shape `{ "status", "message", "errors"? }`.

| Method and path | Who |
|---|---|
| `POST /auth/register`, `POST /auth/login` | anyone |
| `GET /users/me` | signed in |
| `GET /users`, `PUT /users/{id}/role` | admin |
| `GET /posts?page&size&sort&categoryId&tagId` | anyone (published posts only) |
| `GET /posts/mine?status=…` | signed in (your own posts) |
| `GET /posts/review-queue` | editor, admin |
| `GET /posts/{id}` | anyone if published; otherwise author and editors |
| `POST /posts`, `PUT /posts/{id}`, `DELETE /posts/{id}` | as allowed by the access policy |
| `POST /posts/{id}/transitions` | as allowed by the workflow |
| `GET /posts/{id}/events` | author and editors |
| `GET /categories`, `GET /tags` | anyone |
| `POST` / `DELETE /categories` | editor, admin |
| `POST /tags` / `DELETE /tags/{id}` | signed in / editor, admin |

## Testing

```bash
cd backend  && ./mvnw verify                      # unit, web-slice and integration tests, plus a JaCoCo report
cd frontend && npm run lint && npm test && npm run build
```

- **Domain rules** (workflow, access policy, sanitizer, rate limiter, sort parsing) are plain Java and tested without
  Spring. One test checks that the actions offered to the UI are *exactly* the actions the API will accept.
- **Services** are tested with Mockito; **security rules and the error format** with Spring MVC slice tests.
- **`EditorialWorkflowIT`** walks a post from draft to published against a real PostgreSQL started by Testcontainers,
  which also exercises the Flyway migrations and Hibernate's schema validation. It is skipped when Docker is not running.
- **Frontend** tests cover the sanitizer, the API error handling, session restore, route guards and the workflow panel.

## What this adds to the tutorial

| Area | In the tutorial | In Marginalia |
|---|---|---|
| Accounts | One user created inside a bean; login only | Registration, three roles, admin user management, sign-in throttling, `GET /users/me`, first admin from configuration |
| Authorization | Any signed-in user could edit or delete any post; drafts were readable by ID | Role and ownership policy, unit-tested; hidden posts answer `404` |
| Content lifecycle | Author flips a post between draft and published | Review workflow with comments, audit trail and scheduled publishing |
| Concurrency | None | Optimistic locking, with `409` handling in the UI |
| Database | `ddl-auto=update` | Flyway migrations, `ddl-auto=validate`, constraints that enforce invariants (for example a published post always has a publish date) |
| Queries | Whole post lists; categories loaded every post just to count them | Pagination with a stable sort, grouped count queries, entity graphs and batch fetching |
| API | One unpaged list; validation errors fell through to a generic handler | `PageResponse`, whitelisted sorting, excerpts, one error format with per-field messages |
| Content safety | Narrow client-side allow-list only | Server-side allow-list (jsoup) plus DOMPurify; links forced to `rel="noopener noreferrer nofollow"` |
| Configuration | Secrets committed in `application.properties` | Environment variables, typed and validated, application fails fast without a secret |
| Frontend | Provided as-is; did not pass its own type-check or lint | Re-built UI: role-aware, URL-driven filters and pagination, theme and typography, the editor loaded on demand (the initial bundle is about 30 % smaller than without that split) |
| Tests and delivery | One `contextLoads` test | Test pyramid described above, Docker images, Compose, GitHub Actions, Dependabot |

## Project structure

```
backend/    Spring Boot application (dev.marginalia.*) and Flyway migrations
frontend/   React single-page app
docs/       Architecture, workflow rules, roadmap
.github/    CI workflow and Dependabot configuration
```

## Known limitations

- The access token is kept in `localStorage`; a hardened setup would use a short-lived token plus a refresh token in an
  `httpOnly` cookie (see the [roadmap](docs/roadmap.md)).
- The sign-in rate limiter and the scheduler run in memory in a single instance. Several instances would need a shared
  store and a scheduler lock.
- There is no email notification, full-text search or revision history yet (roadmap).

## Credits and license

Based on the [Devtiro blog app](https://youtu.be/Gd6AQsthXNY) by Devtiro Ltd. Released under the MIT license, see
[LICENSE](LICENSE) and [NOTICE.md](NOTICE.md).
