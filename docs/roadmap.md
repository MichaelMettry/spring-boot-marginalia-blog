# Roadmap

Ordered by how much each item teaches and how visible it is in a demo.

1. **Revision history with a diff view.** Store an immutable revision on every save and show what changed between two
   versions, so a reviewer can see what the author changed after feedback. Natural fit for the existing audit trail.
2. **Full-text search.** PostgreSQL `tsvector` with a GIN index, ranked results and highlighted snippets; the search box
   in the header filters the same listing the home page uses.
3. **Reading experience.** Syntax-highlighted code blocks, a table of contents, readable URLs (slugs), an RSS feed and
   Open Graph tags for sharing.
4. **Session hardening.** Short-lived access tokens plus a rotating refresh token in an `httpOnly` cookie, CSRF
   protection for the refresh endpoint.
5. **Notifications.** Email the editors when something is submitted and the author when changes are requested or the
   post is published (publish events through an outbox table so a failed email never loses an event).
6. **Production readiness.** Structured logs, Micrometer metrics, ShedLock for the scheduler, a shared store for the
   rate limiter, and a deployment (for example Fly.io or Render) with a public demo link.
7. **End-to-end tests.** A Playwright suite that drives the real UI through the review flow.
