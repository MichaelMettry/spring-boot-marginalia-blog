import axios from "axios";

// ---------------------------------------------------------------- types (mirror the backend DTOs)

export type Role = "AUTHOR" | "EDITOR" | "ADMIN";

export type PostStatus =
  | "DRAFT"
  | "IN_REVIEW"
  | "CHANGES_REQUESTED"
  | "SCHEDULED"
  | "PUBLISHED"
  | "ARCHIVED";

export type WorkflowAction =
  | "SUBMIT"
  | "WITHDRAW"
  | "APPROVE"
  | "REQUEST_CHANGES"
  | "PUBLISH"
  | "ARCHIVE"
  | "RESTORE";

export interface User {
  id: string;
  name: string;
  email: string;
  role: Role;
}

export interface AuthResponse {
  token: string;
  /** Lifetime of the token in seconds. */
  expiresIn: number;
  user: User;
}

export interface Ref {
  id: string;
  name: string;
}

export interface Author {
  id: string;
  name: string;
}

/** Categories and tags carry the number of published posts that use them. */
export interface Category extends Ref {
  postCount: number;
}

export interface Tag extends Ref {
  postCount: number;
}

export interface PostSummary {
  id: string;
  title: string;
  excerpt: string;
  status: PostStatus;
  readingTime: number;
  author: Author;
  category: Ref;
  tags: Ref[];
  createdAt: string;
  publishedAt: string | null;
}

/** What the signed-in viewer may do with a post, decided by the server. */
export interface Permissions {
  canEdit: boolean;
  canDelete: boolean;
  canViewActivity: boolean;
  actions: WorkflowAction[];
}

export interface Post {
  id: string;
  title: string;
  content: string;
  status: PostStatus;
  readingTime: number;
  author: Author;
  category: Ref;
  tags: Ref[];
  createdAt: string;
  updatedAt: string;
  publishedAt: string | null;
  scheduledFor: string | null;
  version: number;
  permissions: Permissions;
}

export interface PostEvent {
  id: string;
  action: WorkflowAction;
  fromStatus: PostStatus;
  toStatus: PostStatus;
  /** Null when the system acted, e.g. scheduled publishing. */
  actor: Author | null;
  comment: string | null;
  createdAt: string;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface PostInput {
  title: string;
  content: string;
  categoryId: string;
  tagIds: string[];
}

export interface FieldIssue {
  field: string;
  message: string;
}

// ---------------------------------------------------------------- errors

/** Every failed request is turned into one of these, whatever went wrong. */
export class ApiError extends Error {
  readonly status: number;
  readonly errors: FieldIssue[];

  constructor(status: number, message: string, errors: FieldIssue[] = []) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.errors = errors;
  }

  fieldMessage(field: string): string | undefined {
    return this.errors.find((issue) => issue.field === field)?.message;
  }
}

interface ErrorBody {
  status?: number;
  message?: string;
  errors?: FieldIssue[];
}

export function toApiError(error: unknown): ApiError {
  if (error instanceof ApiError) {
    return error;
  }
  if (axios.isAxiosError(error)) {
    if (error.response) {
      const body = error.response.data as ErrorBody | undefined;
      return new ApiError(error.response.status, body?.message ?? "Something went wrong", body?.errors ?? []);
    }
    return new ApiError(0, "Cannot reach the server. Check your connection and try again.");
  }
  return new ApiError(0, error instanceof Error ? error.message : "Something went wrong");
}

// ---------------------------------------------------------------- token storage

const TOKEN_KEY = "marginalia.token";

/**
 * The access token lives in localStorage. That keeps the app simple, at the price that any script injected into the
 * page could read it, which is why post HTML is sanitized on the server and again in the browser.
 */
export const tokenStore = {
  get(): string | null {
    try {
      return localStorage.getItem(TOKEN_KEY);
    } catch {
      return null;
    }
  },
  set(token: string): void {
    try {
      localStorage.setItem(TOKEN_KEY, token);
    } catch {
      // Storage can be unavailable (private mode); the session then simply lasts until the page is closed.
    }
  },
  clear(): void {
    try {
      localStorage.removeItem(TOKEN_KEY);
    } catch {
      // Nothing to clear if storage is unavailable.
    }
  },
};

// ---------------------------------------------------------------- HTTP client

const client = axios.create({
  baseURL: "/api/v1",
  headers: { "Content-Type": "application/json" },
});

client.interceptors.request.use((config) => {
  const token = tokenStore.get();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

let onUnauthorized: (() => void) | null = null;

/** Called when the server rejects a stored token (expired or revoked) so the UI can sign the user out. */
export function setUnauthorizedHandler(handler: (() => void) | null): void {
  onUnauthorized = handler;
}

client.interceptors.response.use(
  (response) => response,
  (error: unknown) => {
    const apiError = toApiError(error);
    const url = axios.isAxiosError(error) ? error.config?.url ?? "" : "";
    if (apiError.status === 401 && !url.startsWith("/auth/") && tokenStore.get()) {
      tokenStore.clear();
      onUnauthorized?.();
    }
    return Promise.reject(apiError);
  },
);

function pageParams(page: number, size: number): URLSearchParams {
  const params = new URLSearchParams();
  params.set("page", String(page));
  params.set("size", String(size));
  return params;
}

export interface PostQuery {
  /** Zero-based page index. */
  page?: number;
  size?: number;
  categoryId?: string;
  tagId?: string;
  sort?: string;
}

// ---------------------------------------------------------------- API

export const apiService = {
  // auth
  async register(name: string, email: string, password: string): Promise<AuthResponse> {
    return (await client.post<AuthResponse>("/auth/register", { name, email, password })).data;
  },
  async login(email: string, password: string): Promise<AuthResponse> {
    return (await client.post<AuthResponse>("/auth/login", { email, password })).data;
  },
  async getMe(): Promise<User> {
    return (await client.get<User>("/users/me")).data;
  },

  // posts
  async getPosts(query: PostQuery = {}): Promise<Page<PostSummary>> {
    const params = pageParams(query.page ?? 0, query.size ?? 10);
    if (query.categoryId) params.set("categoryId", query.categoryId);
    if (query.tagId) params.set("tagId", query.tagId);
    if (query.sort) params.set("sort", query.sort);
    return (await client.get<Page<PostSummary>>("/posts", { params })).data;
  },
  async getMyPosts(statuses: PostStatus[], page = 0, size = 10): Promise<Page<PostSummary>> {
    const params = pageParams(page, size);
    statuses.forEach((status) => params.append("status", status));
    return (await client.get<Page<PostSummary>>("/posts/mine", { params })).data;
  },
  async getReviewQueue(page = 0, size = 10): Promise<Page<PostSummary>> {
    return (await client.get<Page<PostSummary>>("/posts/review-queue", { params: pageParams(page, size) })).data;
  },
  async getPost(id: string): Promise<Post> {
    return (await client.get<Post>(`/posts/${id}`)).data;
  },
  async createPost(input: PostInput): Promise<Post> {
    return (await client.post<Post>("/posts", input)).data;
  },
  async updatePost(id: string, input: PostInput, version: number): Promise<Post> {
    return (await client.put<Post>(`/posts/${id}`, { ...input, version })).data;
  },
  async deletePost(id: string): Promise<void> {
    await client.delete(`/posts/${id}`);
  },
  async transitionPost(
    id: string,
    action: WorkflowAction,
    options: { comment?: string; publishAt?: string } = {},
  ): Promise<Post> {
    return (await client.post<Post>(`/posts/${id}/transitions`, { action, ...options })).data;
  },
  async getPostEvents(id: string): Promise<PostEvent[]> {
    return (await client.get<PostEvent[]>(`/posts/${id}/events`)).data;
  },

  // categories and tags
  async getCategories(): Promise<Category[]> {
    return (await client.get<Category[]>("/categories")).data;
  },
  async createCategory(name: string): Promise<Category> {
    return (await client.post<Category>("/categories", { name })).data;
  },
  async deleteCategory(id: string): Promise<void> {
    await client.delete(`/categories/${id}`);
  },
  async getTags(): Promise<Tag[]> {
    return (await client.get<Tag[]>("/tags")).data;
  },
  async createTags(names: string[]): Promise<Tag[]> {
    return (await client.post<Tag[]>("/tags", { names })).data;
  },
  async deleteTag(id: string): Promise<void> {
    await client.delete(`/tags/${id}`);
  },

  // administration
  async getUsers(): Promise<User[]> {
    return (await client.get<User[]>("/users")).data;
  },
  async updateUserRole(id: string, role: Role): Promise<User> {
    return (await client.put<User>(`/users/${id}/role`, { role })).data;
  },
};
