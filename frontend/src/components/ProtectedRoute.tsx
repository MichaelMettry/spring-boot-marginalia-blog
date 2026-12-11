import type { ReactNode } from "react";
import { Navigate, useLocation } from "react-router-dom";
import { useAuth } from "../hooks/useAuth";
import type { Role } from "../services/apiService";
import { EmptyState, PageSpinner } from "./Feedback";

/** Sends visitors to the login page, and shows a clear message to signed-in users who lack the required role. */
export function ProtectedRoute({ children, roles }: { children: ReactNode; roles?: Role[] }) {
  const { isAuthenticated, isLoading, hasRole } = useAuth();
  const location = useLocation();

  if (isLoading) {
    return <PageSpinner />;
  }
  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />;
  }
  if (roles && !hasRole(...roles)) {
    return (
      <EmptyState title="You do not have access to this page">
        This area is for {roles.map((role) => role.toLowerCase()).join(" and ")} accounts.
      </EmptyState>
    );
  }
  return <>{children}</>;
}
