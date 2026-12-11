import { useState } from "react";
import { Button, Chip, Divider, Modal, ModalBody, ModalContent, ModalFooter, ModalHeader } from "@nextui-org/react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { ActivityTimeline } from "../components/ActivityTimeline";
import { EmptyState, ErrorNotice, PageSpinner } from "../components/Feedback";
import { Prose } from "../components/Prose";
import { StatusBadge } from "../components/StatusBadge";
import { WorkflowPanel } from "../components/WorkflowPanel";
import { useAsyncData } from "../hooks/useAsyncData";
import { usePageTitle } from "../hooks/usePageTitle";
import { formatDate, formatDateTime } from "../lib/format";
import { apiService, toApiError } from "../services/apiService";

export default function PostPage() {
  const { id = "" } = useParams();
  const navigate = useNavigate();
  const { data: post, error, loading, reload, setData } = useAsyncData(() => apiService.getPost(id), [id]);
  usePageTitle(post?.title);

  const [confirmingDelete, setConfirmingDelete] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  if (loading && !post) {
    return <PageSpinner />;
  }
  if (error) {
    return error.status === 404 ? (
      <EmptyState title="This post does not exist">
        It may have been removed, or it is not published yet and visible only to its author and the editors. Signing in may
        help.
      </EmptyState>
    ) : (
      <ErrorNotice error={error} onRetry={reload} />
    );
  }
  if (!post) {
    return null;
  }

  const { permissions } = post;

  const remove = async () => {
    setDeleting(true);
    setDeleteError(null);
    try {
      await apiService.deletePost(post.id);
      navigate("/my-posts");
    } catch (failure) {
      setDeleteError(toApiError(failure).message);
      setDeleting(false);
    }
  };

  return (
    <div className="mx-auto max-w-3xl space-y-8">
      <article>
        <header className="space-y-4">
          <div className="flex flex-wrap items-center gap-2">
            {post.status !== "PUBLISHED" && <StatusBadge status={post.status} size="md" />}
            <Link to={`/?category=${post.category.id}`}>
              <Chip color="primary" variant="flat">
                {post.category.name}
              </Chip>
            </Link>
          </div>
          <h1 className="font-serif text-4xl font-semibold leading-tight sm:text-5xl">{post.title}</h1>
          <p className="text-stone-600">
            By <strong>{post.author.name}</strong>
            {post.publishedAt && (
              <>
                {" · "}
                <time dateTime={post.publishedAt}>{formatDate(post.publishedAt)}</time>
              </>
            )}
            {" · "}
            {post.readingTime} min read
          </p>
          {post.status === "SCHEDULED" && post.scheduledFor && (
            <p className="margin-note not-italic">Scheduled to go live on {formatDateTime(post.scheduledFor)}.</p>
          )}
        </header>

        <Divider className="my-8" />
        <Prose html={post.content} />

        {post.tags.length > 0 && (
          <div className="mt-10 flex flex-wrap gap-2">
            {post.tags.map((tag) => (
              <Link key={tag.id} to={`/?tag=${tag.id}`}>
                <Chip variant="bordered">{tag.name}</Chip>
              </Link>
            ))}
          </div>
        )}
      </article>

      {(permissions.canEdit || permissions.canDelete || permissions.actions.length > 0) && (
        <section aria-label="Manage this post" className="space-y-3">
          <WorkflowPanel post={post} onChange={setData} />
          <div className="flex flex-wrap gap-2">
            {permissions.canEdit && (
              <Button as={Link} to={`/posts/${post.id}/edit`} variant="bordered" size="sm">
                Edit
              </Button>
            )}
            {permissions.canDelete && (
              <Button color="danger" variant="light" size="sm" onPress={() => setConfirmingDelete(true)}>
                Delete
              </Button>
            )}
          </div>
        </section>
      )}

      {permissions.canViewActivity && (
        <section aria-label="Review history">
          <h2 className="mb-4 font-serif text-2xl font-semibold">Review history</h2>
          <ActivityTimeline postId={post.id} version={post.version} />
        </section>
      )}

      <Modal isOpen={confirmingDelete} onClose={() => setConfirmingDelete(false)} placement="center">
        <ModalContent>
          <ModalHeader className="font-serif">Delete this post?</ModalHeader>
          <ModalBody>
            <p>“{post.title}” and its review history will be removed permanently.</p>
            {deleteError && (
              <p role="alert" className="text-sm text-danger">
                {deleteError}
              </p>
            )}
          </ModalBody>
          <ModalFooter>
            <Button variant="light" onPress={() => setConfirmingDelete(false)} isDisabled={deleting}>
              Keep it
            </Button>
            <Button color="danger" onPress={() => void remove()} isLoading={deleting}>
              Delete
            </Button>
          </ModalFooter>
        </ModalContent>
      </Modal>
    </div>
  );
}
