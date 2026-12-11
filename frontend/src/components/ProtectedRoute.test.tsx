import { render, screen } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { describe, expect, it } from "vitest";
import { AuthContext, type AuthState } from "../context/auth-context";
import type { Role } from "../services/apiService";
import { makeUser } from "../test/fixtures";
import { ProtectedRoute } from "./ProtectedRoute";

function authState(role: Role | null, isLoading = false): AuthState {
  const user = role ? makeUser({ role }) : null;
  return {
    user,
    isAuthenticated: user !== null,
    isLoading,
    isEditorial: role === "EDITOR" || role === "ADMIN",
    hasRole: (...roles) => role !== null && roles.includes(role),
    login: async () => {},
    register: async () => {},
    logout: () => {},
  };
}

function renderAt(role: Role | null, roles?: Role[], isLoading = false) {
  return render(
    <AuthContext.Provider value={authState(role, isLoading)}>
      <MemoryRouter initialEntries={["/secret"]}>
        <Routes>
          <Route path="/login" element={<p>Login page</p>} />
          <Route
            path="/secret"
            element={
              <ProtectedRoute roles={roles}>
                <p>Secret content</p>
              </ProtectedRoute>
            }
          />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  );
}

describe("ProtectedRoute", () => {
  it("sends visitors to the login page", () => {
    renderAt(null);
    expect(screen.getByText("Login page")).toBeInTheDocument();
    expect(screen.queryByText("Secret content")).not.toBeInTheDocument();
  });

  it("shows the page to any signed-in user when no role is required", () => {
    renderAt("AUTHOR");
    expect(screen.getByText("Secret content")).toBeInTheDocument();
  });

  it("tells signed-in users without the required role why they cannot enter", () => {
    renderAt("AUTHOR", ["EDITOR", "ADMIN"]);
    expect(screen.getByText("You do not have access to this page")).toBeInTheDocument();
    expect(screen.queryByText("Secret content")).not.toBeInTheDocument();
  });

  it("admits users with a required role", () => {
    renderAt("EDITOR", ["EDITOR", "ADMIN"]);
    expect(screen.getByText("Secret content")).toBeInTheDocument();
  });

  it("waits while the session is being restored instead of bouncing to login", () => {
    renderAt(null, undefined, true);
    expect(screen.queryByText("Login page")).not.toBeInTheDocument();
    expect(screen.getByRole("status")).toBeInTheDocument();
  });
});
