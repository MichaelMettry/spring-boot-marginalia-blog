import { act, render, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { useAuth } from "../hooks/useAuth";
import { apiService, tokenStore } from "../services/apiService";
import { makeUser } from "../test/fixtures";
import { AuthProvider } from "./AuthProvider";

afterEach(() => {
  vi.restoreAllMocks();
});

function Probe() {
  const { user, isLoading, isEditorial, login, logout } = useAuth();
  return (
    <div>
      <p data-testid="state">{isLoading ? "loading" : (user?.name ?? "anonymous")}</p>
      <p data-testid="editorial">{String(isEditorial)}</p>
      <button onClick={() => void login("ada@test.dev", "Password-123")}>login</button>
      <button onClick={logout}>logout</button>
    </div>
  );
}

describe("AuthProvider", () => {
  it("starts anonymous without calling the server when there is no token", () => {
    const getMe = vi.spyOn(apiService, "getMe");
    render(
      <AuthProvider>
        <Probe />
      </AuthProvider>,
    );
    expect(screen.getByTestId("state")).toHaveTextContent("anonymous");
    expect(getMe).not.toHaveBeenCalled();
  });

  it("restores the session from a stored token by asking the server who it belongs to", async () => {
    tokenStore.set("stored-token");
    vi.spyOn(apiService, "getMe").mockResolvedValue(makeUser({ name: "Eve Editor", role: "EDITOR" }));
    render(
      <AuthProvider>
        <Probe />
      </AuthProvider>,
    );

    expect(screen.getByTestId("state")).toHaveTextContent("loading");
    await waitFor(() => expect(screen.getByTestId("state")).toHaveTextContent("Eve Editor"));
    expect(screen.getByTestId("editorial")).toHaveTextContent("true");
  });

  it("drops a token the server no longer accepts", async () => {
    tokenStore.set("expired-token");
    vi.spyOn(apiService, "getMe").mockRejectedValue(new Error("401"));
    render(
      <AuthProvider>
        <Probe />
      </AuthProvider>,
    );

    await waitFor(() => expect(screen.getByTestId("state")).toHaveTextContent("anonymous"));
    expect(tokenStore.get()).toBeNull();
  });

  it("stores the token on login and clears it on logout", async () => {
    vi.spyOn(apiService, "login").mockResolvedValue({
      token: "fresh-token",
      expiresIn: 3600,
      user: makeUser({ name: "Ada Author" }),
    });
    render(
      <AuthProvider>
        <Probe />
      </AuthProvider>,
    );

    await act(async () => screen.getByText("login").click());
    await waitFor(() => expect(screen.getByTestId("state")).toHaveTextContent("Ada Author"));
    expect(tokenStore.get()).toBe("fresh-token");

    await act(async () => screen.getByText("logout").click());
    expect(screen.getByTestId("state")).toHaveTextContent("anonymous");
    expect(tokenStore.get()).toBeNull();
  });
});
