import { useState, type FormEvent } from "react";
import { Button, Input } from "@nextui-org/react";
import { Link } from "react-router-dom";
import { EmptyState, ErrorNotice, PageSpinner } from "../components/Feedback";
import { useAsyncData } from "../hooks/useAsyncData";
import { useAuth } from "../hooks/useAuth";
import { usePageTitle } from "../hooks/usePageTitle";
import { apiService, toApiError } from "../services/apiService";

export default function TagsPage() {
  usePageTitle("Tags");
  const { isAuthenticated, isEditorial } = useAuth();
  const { data, error, loading, reload } = useAsyncData(() => apiService.getTags(), []);
  const [name, setName] = useState("");
  const [message, setMessage] = useState<string | null>(null);

  const create = async (event: FormEvent) => {
    event.preventDefault();
    setMessage(null);
    try {
      await apiService.createTags([name]);
      setName("");
      reload();
    } catch (failure) {
      const apiError = toApiError(failure);
      setMessage(apiError.errors[0]?.message ?? apiError.message);
    }
  };

  const remove = async (id: string) => {
    setMessage(null);
    try {
      await apiService.deleteTag(id);
      reload();
    } catch (failure) {
      setMessage(toApiError(failure).message);
    }
  };

  return (
    <div className="mx-auto max-w-2xl">
      <h1 className="mb-6 font-serif text-3xl font-semibold">Tags</h1>

      {isAuthenticated && (
        <form onSubmit={create} className="mb-6 flex items-start gap-2">
          <Input label="New tag" value={name} onValueChange={setName} size="sm" />
          <Button type="submit" color="primary" size="lg" isDisabled={!name.trim()}>
            Add
          </Button>
        </form>
      )}
      {message && (
        <p role="alert" className="margin-note mb-6 not-italic">
          {message}
        </p>
      )}

      {error ? (
        <ErrorNotice error={error} onRetry={reload} />
      ) : loading && !data ? (
        <PageSpinner />
      ) : data && data.length === 0 ? (
        <EmptyState title="No tags yet">Tags are created while writing a post.</EmptyState>
      ) : (
        <ul className="divide-y divide-stone-200 rounded-large border border-stone-200 bg-white/70">
          {data?.map((tag) => (
            <li key={tag.id} className="flex items-center justify-between px-5 py-3">
              <Link to={`/?tag=${tag.id}`} className="font-serif text-lg hover:text-primary">
                {tag.name}
              </Link>
              <span className="flex items-center gap-4 text-sm text-stone-500">
                {tag.postCount} published
                {isEditorial && (
                  <Button size="sm" color="danger" variant="light" onPress={() => void remove(tag.id)}>
                    Delete
                  </Button>
                )}
              </span>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
