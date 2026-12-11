import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { apiService } from "../services/apiService";
import { makePermissions, makePost } from "../test/fixtures";
import { WorkflowPanel } from "./WorkflowPanel";

afterEach(() => {
  vi.restoreAllMocks();
});

describe("WorkflowPanel", () => {
  it("renders nothing when the server allows no actions", () => {
    const { container } = render(<WorkflowPanel post={makePost()} onChange={vi.fn()} />);
    expect(container).toBeEmptyDOMElement();
  });

  it("offers exactly the actions the server allows", () => {
    const post = makePost({ status: "IN_REVIEW", permissions: makePermissions({ actions: ["APPROVE", "REQUEST_CHANGES"] }) });
    render(<WorkflowPanel post={post} onChange={vi.fn()} />);

    expect(screen.getByRole("button", { name: "Approve" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Request changes" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Archive" })).not.toBeInTheDocument();
  });

  it("runs a one-click action and hands the updated post to the page", async () => {
    const updated = makePost({ status: "DRAFT", version: 4 });
    const transition = vi.spyOn(apiService, "transitionPost").mockResolvedValue(updated);
    const onChange = vi.fn();
    const post = makePost({ status: "IN_REVIEW", permissions: makePermissions({ actions: ["WITHDRAW"] }) });
    render(<WorkflowPanel post={post} onChange={onChange} />);

    await userEvent.click(screen.getByRole("button", { name: "Withdraw" }));

    await waitFor(() => expect(onChange).toHaveBeenCalledWith(updated));
    expect(transition).toHaveBeenCalledWith("post-1", "WITHDRAW", {});
  });

  it("asks for an explanation before requesting changes", async () => {
    const transition = vi.spyOn(apiService, "transitionPost");
    const post = makePost({ status: "IN_REVIEW", permissions: makePermissions({ actions: ["REQUEST_CHANGES"] }) });
    render(<WorkflowPanel post={post} onChange={vi.fn()} />);

    await userEvent.click(screen.getByRole("button", { name: "Request changes" }));
    await userEvent.click(await screen.findByRole("button", { name: "Send feedback" }));

    expect(await screen.findByText("Please write a short explanation first.")).toBeInTheDocument();
    expect(transition).not.toHaveBeenCalled();
  });

  it("sends the explanation along with the request", async () => {
    const updated = makePost({ status: "CHANGES_REQUESTED", version: 5 });
    const transition = vi.spyOn(apiService, "transitionPost").mockResolvedValue(updated);
    const onChange = vi.fn();
    const post = makePost({ status: "IN_REVIEW", permissions: makePermissions({ actions: ["REQUEST_CHANGES"] }) });
    render(<WorkflowPanel post={post} onChange={onChange} />);

    await userEvent.click(screen.getByRole("button", { name: "Request changes" }));
    await userEvent.type(await screen.findByLabelText(/What needs to change/), "Add an introduction");
    await userEvent.click(screen.getByRole("button", { name: "Send feedback" }));

    await waitFor(() => expect(onChange).toHaveBeenCalledWith(updated));
    expect(transition).toHaveBeenCalledWith("post-1", "REQUEST_CHANGES", {
      comment: "Add an introduction",
      publishAt: undefined,
    });
  });

  it("shows the server's message when a transition is refused", async () => {
    vi.spyOn(apiService, "transitionPost").mockRejectedValue(new Error("You are not allowed to withdraw this post"));
    const post = makePost({ status: "IN_REVIEW", permissions: makePermissions({ actions: ["WITHDRAW"] }) });
    render(<WorkflowPanel post={post} onChange={vi.fn()} />);

    await userEvent.click(screen.getByRole("button", { name: "Withdraw" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("You are not allowed to withdraw this post");
  });
});
