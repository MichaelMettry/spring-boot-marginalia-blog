import type { Permissions, Post, PostSummary, User } from "../services/apiService";

export function makeUser(overrides: Partial<User> = {}): User {
  return { id: "user-1", name: "Ada Author", email: "ada@test.dev", role: "AUTHOR", ...overrides };
}

export function makePermissions(overrides: Partial<Permissions> = {}): Permissions {
  return { canEdit: false, canDelete: false, canViewActivity: false, actions: [], ...overrides };
}

export function makePost(overrides: Partial<Post> = {}): Post {
  return {
    id: "post-1",
    title: "Notes on optimistic locking",
    content: "<p>Two editors, one post.</p>",
    status: "DRAFT",
    readingTime: 1,
    author: { id: "user-1", name: "Ada Author" },
    category: { id: "cat-1", name: "Engineering" },
    tags: [{ id: "tag-1", name: "databases" }],
    createdAt: "2026-12-01T10:00:00Z",
    updatedAt: "2026-12-02T10:00:00Z",
    publishedAt: null,
    scheduledFor: null,
    version: 3,
    permissions: makePermissions(),
    ...overrides,
  };
}

export function makeSummary(overrides: Partial<PostSummary> = {}): PostSummary {
  return {
    id: "post-1",
    title: "Notes on optimistic locking",
    excerpt: "Two editors, one post.",
    status: "PUBLISHED",
    readingTime: 3,
    author: { id: "user-1", name: "Ada Author" },
    category: { id: "cat-1", name: "Engineering" },
    tags: [{ id: "tag-1", name: "databases" }],
    createdAt: "2026-12-01T10:00:00Z",
    publishedAt: "2026-12-02T10:00:00Z",
    ...overrides,
  };
}
