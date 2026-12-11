import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { STATUS_LABEL } from "../lib/status";
import type { PostStatus } from "../services/apiService";
import { StatusBadge } from "./StatusBadge";

describe("StatusBadge", () => {
  it.each(Object.keys(STATUS_LABEL) as PostStatus[])("shows a readable label for %s", (status) => {
    render(<StatusBadge status={status} />);
    expect(screen.getByText(STATUS_LABEL[status])).toBeInTheDocument();
  });
});
