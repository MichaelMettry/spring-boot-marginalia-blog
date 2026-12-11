import { Button, Tab, Tabs } from "@nextui-org/react";
import { Link, useSearchParams } from "react-router-dom";
import { ErrorNotice, PageSpinner } from "../components/Feedback";
import { Pager } from "../components/Pager";
import { PostList } from "../components/PostList";
import { useAsyncData } from "../hooks/useAsyncData";
import { usePageTitle } from "../hooks/usePageTitle";
import { STATUS_FILTERS } from "../lib/status";
import { apiService } from "../services/apiService";

export default function MyPostsPage() {
  usePageTitle("My posts");
  const [params, setParams] = useSearchParams();
  const filterKey = params.get("status") ?? "all";
  const page = Math.max(0, Number(params.get("page")) || 0);
  const filter = STATUS_FILTERS.find((candidate) => candidate.key === filterKey) ?? STATUS_FILTERS[0];

  const { data, error, loading, reload } = useAsyncData(
    () => apiService.getMyPosts(filter.statuses, page, 10),
    [filter.key, page],
  );

  return (
    <div>
      <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
        <h1 className="font-serif text-3xl font-semibold">My posts</h1>
        <Button as={Link} to="/posts/new" color="primary">
          Write a new post
        </Button>
      </div>

      <Tabs
        aria-label="Filter by status"
        variant="underlined"
        color="primary"
        selectedKey={filter.key}
        onSelectionChange={(key) => setParams(key === "all" ? {} : { status: String(key) })}
      >
        {STATUS_FILTERS.map((option) => (
          <Tab key={option.key} title={option.label} />
        ))}
      </Tabs>

      <section className="mt-6" aria-live="polite">
        {error ? (
          <ErrorNotice error={error} onRetry={reload} />
        ) : loading && !data ? (
          <PageSpinner />
        ) : (
          data && (
            <>
              <PostList
                posts={data.content}
                showStatus
                emptyTitle="No posts here"
                emptyHint="Write something and it will show up in this list."
              />
              <Pager
                page={data.page}
                totalPages={data.totalPages}
                onChange={(next) => setParams({ ...(filter.key === "all" ? {} : { status: filter.key }), page: String(next) })}
              />
            </>
          )
        )}
      </section>
    </div>
  );
}
