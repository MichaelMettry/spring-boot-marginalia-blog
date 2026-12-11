import { useState, type FormEvent } from "react";
import { Button, Input } from "@nextui-org/react";
import { Link } from "react-router-dom";
import { EmptyState, ErrorNotice, PageSpinner } from "../components/Feedback";
import { useAsyncData } from "../hooks/useAsyncData";
import { useAuth } from "../hooks/useAuth";
import { usePageTitle } from "../hooks/usePageTitle";
import { apiService, toApiError } from "../services/apiService";

export default function CategoriesPage() {
  usePageTitle("Categories");
  const { isEditorial } = useAuth();
  const { data, error, loading, reload } = useAsyncData(() => apiService.getCategories(), []);
  const [name, setName] = useState("");
  const [message, setMessage] = useState<string | null>(null);

  const create = async (event: FormEvent) => {
    event.preventDefault();
    setMessage(null);
    try {
      await apiService.createCategory(name);
      setName("");
      reload();
    } catch (failure) {
      const apiError = toApiError(failure);
      setMessage(apiError.fieldMessage("name") ?? apiError.message);
    }
  };

  const remove = async (id: string) => {
    setMessage(null);
    try {
      await apiService.deleteCategory(id);
      reload();
    } catch (failure) {
      setMessage(toApiError(failure).message);
    }
  };

  return (
    <div className="mx-auto max-w-2xl">
      <h1 className="mb-6 font-serif text-3xl font-semibold">Categories</h1>

      {isEditorial && (
        <form onSubmit={create} className="mb-6 flex items-start gap-2">
          <Input label="New category" value={name} onValueChange={setName} size="sm" />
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
        <EmptyState title="No categories yet">{isEditorial ? "Add the first one above." : "Editors add categories."}</EmptyState>
      ) : (
        <ul className="divide-y divide-stone-200 rounded-large border border-stone-200 bg-white/70">
          {data?.map((category) => (
            <li key={category.id} className="flex items-center justify-between px-5 py-3">
              <Link to={`/?category=${category.id}`} className="font-serif text-lg hover:text-primary">
                {category.name}
              </Link>
              <span className="flex items-center gap-4 text-sm text-stone-500">
                {category.postCount} published
                {isEditorial && (
                  <Button size="sm" color="danger" variant="light" onPress={() => void remove(category.id)}>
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
