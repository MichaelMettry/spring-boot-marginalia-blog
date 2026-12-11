import { useCallback, useEffect, useMemo, useState, type ReactNode } from "react";
import { apiService, setUnauthorizedHandler, tokenStore, type Role, type User } from "../services/apiService";
import { AuthContext, type AuthState } from "./auth-context";

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(() => tokenStore.get() !== null);

  // If the server stops accepting the stored token (expired, user disabled), drop the session.
  useEffect(() => {
    setUnauthorizedHandler(() => setUser(null));
    return () => setUnauthorizedHandler(null);
  }, []);

  // Restore the session on first load: the token alone says nothing about the current role, the server does.
  useEffect(() => {
    if (!tokenStore.get()) {
      return;
    }
    let canceled = false;
    apiService
      .getMe()
      .then((me) => {
        if (!canceled) setUser(me);
      })
      .catch(() => tokenStore.clear())
      .finally(() => {
        if (!canceled) setIsLoading(false);
      });
    return () => {
      canceled = true;
    };
  }, []);

  const login = useCallback(async (email: string, password: string) => {
    const response = await apiService.login(email, password);
    tokenStore.set(response.token);
    setUser(response.user);
  }, []);

  const register = useCallback(async (name: string, email: string, password: string) => {
    const response = await apiService.register(name, email, password);
    tokenStore.set(response.token);
    setUser(response.user);
  }, []);

  const logout = useCallback(() => {
    tokenStore.clear();
    setUser(null);
  }, []);

  const value = useMemo<AuthState>(
    () => ({
      user,
      isAuthenticated: user !== null,
      isLoading,
      isEditorial: user?.role === "EDITOR" || user?.role === "ADMIN",
      hasRole: (...roles: Role[]) => user !== null && roles.includes(user.role),
      login,
      register,
      logout,
    }),
    [user, isLoading, login, register, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
