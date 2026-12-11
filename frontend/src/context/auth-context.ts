import { createContext } from "react";
import type { Role, User } from "../services/apiService";

export interface AuthState {
  user: User | null;
  isAuthenticated: boolean;
  /** True while a stored token is being checked against the server on first load. */
  isLoading: boolean;
  /** Editors and admins take part in review. */
  isEditorial: boolean;
  hasRole: (...roles: Role[]) => boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (name: string, email: string, password: string) => Promise<void>;
  logout: () => void;
}

export const AuthContext = createContext<AuthState | undefined>(undefined);
