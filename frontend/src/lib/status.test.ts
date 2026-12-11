import { describe, expect, it } from "vitest";
import type { PostStatus } from "../services/apiService";
import { ACTION_LABEL, STATUS_FILTERS, STATUS_LABEL } from "./status";

describe("status helpers", () => {
  it("has a label for every status and action", () => {
    expect(Object.keys(STATUS_LABEL)).toHaveLength(6);
    expect(Object.keys(ACTION_LABEL)).toHaveLength(7);
  });

  it("offers a filter tab for every status, plus 'All'", () => {
    const covered = STATUS_FILTERS.flatMap((filter) => filter.statuses);
    const everyStatus = Object.keys(STATUS_LABEL) as PostStatus[];
    expect(new Set(covered)).toEqual(new Set(everyStatus));
    expect(STATUS_FILTERS[0]).toMatchObject({ key: "all", statuses: [] });
  });
});
