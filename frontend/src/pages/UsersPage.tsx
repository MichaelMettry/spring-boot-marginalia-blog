import { useState } from "react";
import { Select, SelectItem } from "@nextui-org/react";
import { ErrorNotice, PageSpinner } from "../components/Feedback";
import { useAsyncData } from "../hooks/useAsyncData";
import { useAuth } from "../hooks/useAuth";
import { usePageTitle } from "../hooks/usePageTitle";
import { apiService, toApiError, type Role } from "../services/apiService";

const ROLES: Role[] = ["AUTHOR", "EDITOR", "ADMIN"];

/** Admin-only: promote authors to editors, or hand out admin rights. */
export default function UsersPage() {
  usePageTitle("Users");
  const { user: me } = useAuth();
  const { data, error, loading, reload } = useAsyncData(() => apiService.getUsers(), []);
  const [message, setMessage] = useState<string | null>(null);

  const changeRole = async (id: string, role: Role) => {
    setMessage(null);
    try {
      await apiService.updateUserRole(id, role);
    } catch (failure) {
      setMessage(toApiError(failure).message);
    }
    reload();
  };

  return (
    <div className="mx-auto max-w-3xl">
      <h1 className="mb-1 font-serif text-3xl font-semibold">Users</h1>
      <p className="mb-6 text-stone-600">
        Authors write and submit posts. Editors also review and publish. Admins also manage users.
      </p>
      {message && (
        <p role="alert" className="margin-note mb-6 not-italic">
          {message}
        </p>
      )}

      {error ? (
        <ErrorNotice error={error} onRetry={reload} />
      ) : loading && !data ? (
        <PageSpinner />
      ) : (
        <ul className="divide-y divide-stone-200 rounded-large border border-stone-200 bg-white/70">
          {data?.map((person) => (
            <li key={person.id} className="flex flex-wrap items-center justify-between gap-3 px-5 py-3">
              <div>
                <p className="font-medium">
                  {person.name}
                  {person.id === me?.id && <span className="ml-2 text-xs text-stone-500">(you)</span>}
                </p>
                <p className="text-sm text-stone-500">{person.email}</p>
              </div>
              <Select
                aria-label={`Role of ${person.name}`}
                size="sm"
                className="w-36"
                disallowEmptySelection
                selectedKeys={new Set([person.role])}
                onSelectionChange={(keys) => {
                  const next = Array.from(keys as Set<string>)[0] as Role | undefined;
                  if (next && next !== person.role) void changeRole(person.id, next);
                }}
              >
                {ROLES.map((role) => (
                  <SelectItem key={role}>{role.toLowerCase()}</SelectItem>
                ))}
              </Select>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
