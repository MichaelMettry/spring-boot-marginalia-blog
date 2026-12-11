import { useSearchParams } from "react-router-dom";
import { ErrorNotice, PageSpinner } from "../components/Feedback";
import { Pager } from "../components/Pager";
import { PostList } from "../components/PostList";
import { useAsyncData } from "../hooks/useAsyncData";
import { usePageTitle } from "../hooks/usePageTitle";
import { apiService } from "../services/apiService";

export default function ReviewQueuePage() {
  usePageTitle("Review queue");
  const [params, setParams] = useSearchParams();
  const page = Math.max(0, Number(params.get("page")) || 0);
  const { data, error, loading, reload } = useAsyncData(() => apiService.getReviewQueue(page, 10), [page]);

  return (
    <div>
      <h1 className="font-serif text-3xl font-semibold">Review queue</h1>
      <p className="mb-6 mt-1 text-stone-600">Posts waiting for an editor, oldest submission first.</p>

      {error ? (
        <ErrorNotice error={error} onRetry={reload} />
      ) : loading && !data ? (
        <PageSpinner />
      ) : (
        data && (
          <>
            <PostList posts={data.content} emptyTitle="The queue is empty" emptyHint="Nothing is waiting for review." />
            <Pager page={data.page} totalPages={data.totalPages} onChange={(next) => setParams({ page: String(next) })} />
          </>
        )
      )}
    </div>
  );
}
