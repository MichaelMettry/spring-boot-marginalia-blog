# Architecture

## Backend packages (`dev.marginalia`)

| Package | Responsibility |
|---|---|
| `domain` | The rules: `PostWorkflow`, `PostAccessPolicy`, `Viewer`, enums. Plain Java, no framework. |
| `domain.entities` | JPA entities mapped to the Flyway schema |
| `repositories` | Spring Data repositories, query specifications, count projections |
| `services` | Use cases: apply the rules, talk to repositories, map to DTOs inside the transaction |
| `controllers` | HTTP only: parse the request, call a service, return a DTO. `GlobalExceptionHandler` shapes every error |
| `dto`, `mappers` | Request/response records and the entity-to-DTO mapper |
| `security`, `config` | JWT filter and service, sign-in rate limiter, security rules, validated `app.*` properties |
| `util` | HTML sanitizing, excerpts and reading time, sort parameter parsing |

The dependency direction is `controllers → services → domain/repositories`. The domain package depends on nothing,
which is why its rules can be tested in milliseconds and read top to bottom.

## A request, end to end

1. `JwtAuthenticationFilter` reads the `Authorization` header, verifies the token and loads the user. A bad token simply
   leaves the request anonymous.
2. URL rules in `SecurityConfig` decide whether anonymous access is acceptable at all (for example, the public post list).
3. `@PreAuthorize` on a few controller methods adds a coarse role check (review queue, user management).
4. The service loads the post and asks the domain: *may this viewer see it?* If not, it answers `404`.
5. The service asks the domain: *may this viewer do this?* (`PostAccessPolicy`, `PostWorkflow.resolve`) and persists the
   result together with an audit event, in one transaction.
6. The mapper builds the DTO, including the viewer's `permissions`, before the transaction ends.

## Data model

```mermaid
erDiagram
    USERS ||--o{ POSTS : writes
    CATEGORIES ||--o{ POSTS : groups
    POSTS }o--o{ TAGS : "tagged with"
    POSTS ||--o{ POST_EVENTS : "has history"
    USERS |o--o{ POST_EVENTS : "acts in"

    USERS {
        uuid id PK
        string email UK
        string role "AUTHOR, EDITOR, ADMIN"
        boolean enabled
    }
    POSTS {
        uuid id PK
        string status "DRAFT ... ARCHIVED"
        text content "sanitized HTML"
        timestamptz published_at
        timestamptz scheduled_for
        bigint version "optimistic lock"
    }
    POST_EVENTS {
        uuid id PK
        string action
        string from_status
        string to_status
        text comment
    }
```

Invariants are enforced by the database as well as by code, as `CHECK` constraints in
[`V1__baseline_schema.sql`](../backend/src/main/resources/db/migration/V1__baseline_schema.sql): a published post always
has `published_at`, a scheduled post always has `scheduled_for`, and roles and statuses are limited to known values.

## Design decisions

**Workflow as data, not as `if` statements.** The transitions are a list of rules in one class. Adding a status means
adding rows, and the unit tests check every status and role combination. *Trade-off:* a library such as Spring
Statemachine would add features (hooks, persistence) at the cost of a large dependency for ten rules.

**The server tells the UI what is allowed.** Each post carries a `permissions` object. *Why:* duplicating the rules in
TypeScript would let the two drift; with this approach there is nothing to keep in sync.

**`404` instead of `403` for posts you may not see.** Revealing that a draft exists leaks information.

**Optimistic locking (`@Version`) rather than locks.** Editing sessions are long, so holding a database lock is not an
option. The client sends the version it loaded; a mismatch becomes a `409` and the UI offers to load the latest version.

**Flyway plus `ddl-auto=validate`.** The schema is reviewed code, applied the same way everywhere, and Hibernate refuses
to start if an entity no longer matches it.

**`open-in-view` is off, and services return DTOs.** Lazy loading in the web layer hides N+1 queries and can fail late.
Mapping inside the transaction makes every query visible and testable.

**Batch fetching instead of fetching collections with pagination.** A `join fetch` of `tags` combined with `LIMIT` makes
Hibernate paginate in memory. Author and category are fetched with an entity graph (to-one, safe), and tags are loaded
for the whole page in one extra query with `default_batch_fetch_size`. Sorting always ends with the `id` so page
boundaries are stable.

**Sanitize twice.** The server stores only allow-listed HTML, so every consumer of the API is protected; the browser
sanitizes again before rendering, so a bug on one side is not a vulnerability.

**Secrets from the environment, validated at startup.** `app.security.jwt-secret` has no default and must be at least
32 characters, so a misconfigured deployment fails immediately instead of running with a guessable key.

## Testing strategy

| Level | What | Tools |
|---|---|---|
| Unit, no framework | workflow, access policy, sanitizer, limiter, sorting | JUnit, AssertJ |
| Service | orchestration, events, optimistic-lock handling | Mockito |
| Web slice | URL and method security, validation errors, error format | Spring MVC test, Spring Security test |
| Integration | draft → review → published on real PostgreSQL, migrations, schema validation | Testcontainers |
| Frontend | sanitizer, API errors, session restore, route guards, workflow panel | Vitest, Testing Library |

## Known limitations

See [README](../README.md#known-limitations) and the [roadmap](roadmap.md).
