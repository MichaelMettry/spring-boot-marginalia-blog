import { useState } from "react";
import { Button } from "@nextui-org/react";
import { useNavigate, useParams } from "react-router-dom";
import { EmptyState, ErrorNotice, PageSpinner } from "../components/Feedback";
import { PostForm } from "../components/PostForm";
import { useAsyncData } from "../hooks/useAsyncData";
import { usePageTitle } from "../hooks/usePageTitle";
import { apiService, toApiError, type ApiError, type PostInput } from "../services/apiService";

/** Used for both /posts/new and /posts/:id/edit. */
export default function EditPostPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  usePageTitle(id ? "Edit post" : "New post");

  const lookups = useAsyncData(() => Promise.all([apiService.getCategories(), apiService.getTags()]), []);
  const existing = useAsyncData(() => (id ? apiService.getPost(id) : Promise.resolve(null)), [id]);
  const [saveError, setSaveError] = useState<ApiError | null>(null);

  if ((lookups.loading && !lookups.data) || (existing.loading && existing.data === null && !existing.error)) {
    return <PageSpinner />;
  }
  if (lookups.error) {
    return <ErrorNotice error={lookups.error} onRetry={lookups.reload} />;
  }
  if (existing.error) {
    return <ErrorNotice error={existing.error} onRetry={existing.reload} />;
  }
  if (!lookups.data) {
    return null;
  }
  const [categories, tags] = lookups.data;
  const post = existing.data;

  if (id && post && !post.permissions.canEdit) {
    return (
      <EmptyState title="This post cannot be edited right now">
        Authors can edit while a post is a draft or has changes requested. Posts in review are locked, so reviewers see a
        stable version.
      </EmptyState>
    );
  }

  const handleSubmit = async (input: PostInput) => {
    setSaveError(null);
    try {
      const saved = id && post ? await apiService.updatePost(id, input, post.version) : await apiService.createPost(input);
      navigate(`/posts/${saved.id}`);
    } catch (failure) {
      setSaveError(toApiError(failure));
    }
  };

  return (
    <div className="mx-auto max-w-3xl">
      <h1 className="mb-6 font-serif text-3xl font-semibold">{post ? "Edit post" : "Write a new post"}</h1>

      {saveError?.status === 409 && (
        <div role="alert" className="margin-note mb-6 flex flex-wrap items-center justify-between gap-3 not-italic">
          <span>{saveError.message}</span>
          <Button
            size="sm"
            color="secondary"
            variant="flat"
            onPress={() => {
              setSaveError(null);
              existing.reload();
            }}
          >
            Load the latest version
          </Button>
        </div>
      )}

      <PostForm
        // A new key remounts the form with fresh values after the post is reloaded.
        key={post ? `${post.id}-${post.version}` : "new"}
        initial={
          post
            ? {
                title: post.title,
                content: post.content,
                categoryId: post.category.id,
                tagIds: post.tags.map((tag) => tag.id),
              }
            : undefined
        }
        categories={categories}
        tags={tags}
        submitLabel={post ? "Save changes" : "Save draft"}
        error={saveError?.status === 409 ? null : saveError}
        onSubmit={handleSubmit}
        onCreateTags={(names) => apiService.createTags(names)}
      />
      {!post && (
        <p className="mt-4 text-sm text-stone-500">
          Saving creates a draft that only you can see. When it is ready, submit it for review from the post page.
        </p>
      )}
    </div>
  );
}
