import { Chip, Select, SelectItem, Tab, Tabs } from "@nextui-org/react";
import { useSearchParams } from "react-router-dom";
import { ErrorNotice, PageSpinner } from "../components/Feedback";
import { Pager } from "../components/Pager";
import { PostList } from "../components/PostList";
import { useAsyncData } from "../hooks/useAsyncData";
import { usePageTitle } from "../hooks/usePageTitle";
import { apiService } from "../services/apiService";

const PAGE_SIZE = 6;

const SORT_OPTIONS = [
  { key: "publishedAt,desc", label: "Newest first" },
  { key: "publishedAt,asc", label: "Oldest first" },
  { key: "title,asc", label: "Title A to Z" },
];

export default function HomePage() {
  usePageTitle(null);
  const [params, setParams] = useSearchParams();
  const categoryId = params.get("category") ?? "";
  const tagId = params.get("tag") ?? "";
  const page = Math.max(0, Number(params.get("page")) || 0);
  const sort = params.get("sort") ?? SORT_OPTIONS[0].key;

  const filters = useAsyncData(() => Promise.all([apiService.getCategories(), apiService.getTags()]), []);
  const posts = useAsyncData(
    () =>
      apiService.getPosts({
        categoryId: categoryId || undefined,
        tagId: tagId || undefined,
        page,
        size: PAGE_SIZE,
        sort,
      }),
    [categoryId, tagId, page, sort],
  );

  // The URL is the source of truth for filters, so a filtered view can be bookmarked and shared.
  const update = (changes: Record<string, string | null>) => {
    const next = new URLSearchParams(params);
    for (const [key, value] of Object.entries(changes)) {
      if (value) next.set(key, value);
      else next.delete(key);
    }
    if (!("page" in changes)) next.delete("page");
    setParams(next);
  };

  const [categories, tags] = filters.data ?? [[], []];

  return (
    <div>
      <header className="py-8 text-center">
        <h1 className="font-serif text-5xl font-semibold tracking-tight">Marginalia</h1>
        <p className="mx-auto mt-3 max-w-xl font-serif text-lg text-stone-600">
          Writing that has been read, questioned and improved before it is published.
        </p>
      </header>

      <div className="flex flex-wrap items-end justify-between gap-4">
        <Tabs
          aria-label="Categories"
          variant="underlined"
          color="primary"
          selectedKey={categoryId || "all"}
          onSelectionChange={(key) => update({ category: key === "all" ? null : String(key) })}
        >
          <Tab key="all" title="All" />
          {categories.map((category) => (
            <Tab key={category.id} title={`${category.name} (${category.postCount})`} />
          ))}
        </Tabs>

        <Select
          aria-label="Sort posts"
          size="sm"
          className="w-44"
          selectedKeys={new Set([sort])}
          disallowEmptySelection
          onSelectionChange={(keys) => update({ sort: String(Array.from(keys as Set<string>)[0]) })}
        >
          {SORT_OPTIONS.map((option) => (
            <SelectItem key={option.key}>{option.label}</SelectItem>
          ))}
        </Select>
      </div>

      {tags.length > 0 && (
        <div className="mt-4 flex flex-wrap gap-2" aria-label="Filter by tag">
          {tags.map((tag) => (
            <Chip
              key={tag.id}
              as="button"
              size="sm"
              variant={tag.id === tagId ? "solid" : "bordered"}
              color={tag.id === tagId ? "primary" : "default"}
              className="cursor-pointer"
              onClick={() => update({ tag: tag.id === tagId ? null : tag.id })}
            >
              {tag.name}
            </Chip>
          ))}
        </div>
      )}

      <section className="mt-8" aria-live="polite">
        {posts.error ? (
          <ErrorNotice error={posts.error} onRetry={posts.reload} />
        ) : posts.loading && !posts.data ? (
          <PageSpinner />
        ) : (
          posts.data && (
            <>
              <PostList
                posts={posts.data.content}
                emptyTitle="No published posts match these filters"
                emptyHint="Try another category or clear the tag filter."
              />
              <Pager page={posts.data.page} totalPages={posts.data.totalPages} onChange={(next) => update({ page: String(next) })} />
            </>
          )
        )}
      </section>
    </div>
  );
}
