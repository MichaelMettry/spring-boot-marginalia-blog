import { Chip } from "@nextui-org/react";
import { Link } from "react-router-dom";
import { formatDate } from "../lib/format";
import type { PostSummary } from "../services/apiService";
import { EmptyState } from "./Feedback";
import { StatusBadge } from "./StatusBadge";

interface PostListProps {
  posts: PostSummary[];
  /** Show the workflow status; useful on "My posts" and the review queue, noise on the public home page. */
  showStatus?: boolean;
  emptyTitle?: string;
  emptyHint?: string;
}

export function PostList({ posts, showStatus = false, emptyTitle = "Nothing here yet", emptyHint }: PostListProps) {
  if (posts.length === 0) {
    return <EmptyState title={emptyTitle}>{emptyHint}</EmptyState>;
  }
  return (
    <ul className="space-y-5">
      {posts.map((post) => (
        <li key={post.id}>
          <article className="relative rounded-large border border-stone-200 bg-white/70 p-6 transition-shadow hover:shadow-md">
            <div className="mb-2 flex flex-wrap items-center gap-2 text-sm text-stone-500">
              {showStatus && <StatusBadge status={post.status} />}
              <Chip size="sm" variant="flat" color="primary">
                {post.category.name}
              </Chip>
              <span>{post.author.name}</span>
              <span aria-hidden>·</span>
              <time dateTime={post.publishedAt ?? post.createdAt}>{formatDate(post.publishedAt ?? post.createdAt)}</time>
              <span aria-hidden>·</span>
              <span>{post.readingTime} min read</span>
            </div>
            <h2 className="font-serif text-2xl font-semibold leading-snug">
              {/* The pseudo-element stretches the link over the whole card, keeping a single focusable link per post. */}
              <Link to={`/posts/${post.id}`} className="after:absolute after:inset-0 hover:text-primary">
                {post.title}
              </Link>
            </h2>
            <p className="mt-2 font-serif text-stone-700">{post.excerpt}</p>
            {post.tags.length > 0 && (
              <div className="mt-3 flex flex-wrap gap-1.5">
                {post.tags.map((tag) => (
                  <Chip key={tag.id} size="sm" variant="bordered">
                    {tag.name}
                  </Chip>
                ))}
              </div>
            )}
          </article>
        </li>
      ))}
    </ul>
  );
}
