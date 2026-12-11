import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it } from "vitest";
import { makeSummary } from "../test/fixtures";
import { PostList } from "./PostList";

function renderList(props: Partial<Parameters<typeof PostList>[0]> = {}) {
  return render(
    <MemoryRouter>
      <PostList posts={[makeSummary()]} {...props} />
    </MemoryRouter>,
  );
}

describe("PostList", () => {
  it("links each post to its page and shows the meta line", () => {
    renderList();
    expect(screen.getByRole("link", { name: "Notes on optimistic locking" })).toHaveAttribute("href", "/posts/post-1");
    expect(screen.getByText("Engineering")).toBeInTheDocument();
    expect(screen.getByText("3 min read")).toBeInTheDocument();
    expect(screen.getByText("databases")).toBeInTheDocument();
  });

  it("hides the workflow status unless asked to show it", () => {
    const { unmount } = renderList({ posts: [makeSummary({ status: "IN_REVIEW" })] });
    expect(screen.queryByText("In review")).not.toBeInTheDocument();
    unmount();

    renderList({ posts: [makeSummary({ status: "IN_REVIEW" })], showStatus: true });
    expect(screen.getByText("In review")).toBeInTheDocument();
  });

  it("explains an empty list instead of rendering nothing", () => {
    renderList({ posts: [], emptyTitle: "No posts here", emptyHint: "Write something." });
    expect(screen.getByText("No posts here")).toBeInTheDocument();
    expect(screen.getByText("Write something.")).toBeInTheDocument();
  });
});
