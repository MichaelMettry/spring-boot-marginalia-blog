import { describe, expect, it } from "vitest";
import { formatDate, timeAgo, toLocalInputValue } from "./format";

describe("format helpers", () => {
  it("formats nothing as an empty string", () => {
    expect(formatDate(null)).toBe("");
    expect(formatDate(undefined)).toBe("");
  });

  it("describes elapsed time in words", () => {
    const now = new Date("2026-12-10T12:00:00Z").getTime();
    expect(timeAgo("2026-12-10T11:59:40Z", now)).toBe("just now");
    expect(timeAgo("2026-12-10T11:00:00Z", now)).toBe("1 hour ago");
    expect(timeAgo("2026-12-07T12:00:00Z", now)).toBe("3 days ago");
    expect(timeAgo("2026-12-09T12:00:00Z", now)).toBe("yesterday");
  });

  it("builds a datetime-local value in local time", () => {
    expect(toLocalInputValue(new Date(2026, 11, 5, 9, 7))).toBe("2026-12-05T09:07");
  });
});
