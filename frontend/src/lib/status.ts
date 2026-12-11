import type { PostStatus, WorkflowAction } from "../services/apiService";

export type ChipColor = "default" | "primary" | "secondary" | "success" | "warning" | "danger";

export const STATUS_LABEL: Record<PostStatus, string> = {
  DRAFT: "Draft",
  IN_REVIEW: "In review",
  CHANGES_REQUESTED: "Changes requested",
  SCHEDULED: "Scheduled",
  PUBLISHED: "Published",
  ARCHIVED: "Archived",
};

export const STATUS_COLOR: Record<PostStatus, ChipColor> = {
  DRAFT: "default",
  IN_REVIEW: "warning",
  CHANGES_REQUESTED: "danger",
  SCHEDULED: "secondary",
  PUBLISHED: "success",
  ARCHIVED: "default",
};

/** Button labels. */
export const ACTION_LABEL: Record<WorkflowAction, string> = {
  SUBMIT: "Submit for review",
  WITHDRAW: "Withdraw",
  APPROVE: "Approve",
  REQUEST_CHANGES: "Request changes",
  PUBLISH: "Publish",
  ARCHIVE: "Archive",
  RESTORE: "Restore as draft",
};

/** Past tense, for sentences like "Ada approved this post". */
export const ACTION_PAST: Record<WorkflowAction, string> = {
  SUBMIT: "submitted this for review",
  WITHDRAW: "withdrew this",
  APPROVE: "approved this",
  REQUEST_CHANGES: "requested changes",
  PUBLISH: "published this",
  ARCHIVE: "archived this",
  RESTORE: "restored this as a draft",
};

export const ACTION_COLOR: Record<WorkflowAction, ChipColor> = {
  SUBMIT: "primary",
  WITHDRAW: "default",
  APPROVE: "success",
  REQUEST_CHANGES: "danger",
  PUBLISH: "success",
  ARCHIVE: "default",
  RESTORE: "default",
};

/** Filter tabs on "My posts", in the order a post usually travels. */
export const STATUS_FILTERS: { key: string; label: string; statuses: PostStatus[] }[] = [
  { key: "all", label: "All", statuses: [] },
  { key: "DRAFT", label: "Drafts", statuses: ["DRAFT"] },
  { key: "IN_REVIEW", label: "In review", statuses: ["IN_REVIEW"] },
  { key: "CHANGES_REQUESTED", label: "Needs changes", statuses: ["CHANGES_REQUESTED"] },
  { key: "SCHEDULED", label: "Scheduled", statuses: ["SCHEDULED"] },
  { key: "PUBLISHED", label: "Published", statuses: ["PUBLISHED"] },
  { key: "ARCHIVED", label: "Archived", statuses: ["ARCHIVED"] },
];
