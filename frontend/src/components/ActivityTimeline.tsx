import { useAsyncData } from "../hooks/useAsyncData";
import { formatDateTime, timeAgo } from "../lib/format";
import { ACTION_PAST } from "../lib/status";
import { apiService } from "../services/apiService";
import { ErrorNotice } from "./Feedback";
import { StatusBadge } from "./StatusBadge";

/** Review history of a post. Comments are styled as margin notes. Reloads whenever the post version changes. */
export function ActivityTimeline({ postId, version }: { postId: string; version: number }) {
  const { data: events, error, loading, reload } = useAsyncData(() => apiService.getPostEvents(postId), [postId, version]);

  if (error) {
    return <ErrorNotice error={error} onRetry={reload} />;
  }
  if (loading && !events) {
    return <p className="text-sm text-stone-500">Loading history…</p>;
  }
  if (!events || events.length === 0) {
    return <p className="text-sm text-stone-500">No review activity yet.</p>;
  }

  return (
    <ol className="space-y-5" aria-label="Review history">
      {events.map((event) => (
        <li key={event.id}>
          <p className="text-sm">
            <strong>{event.actor?.name ?? "System"}</strong> {ACTION_PAST[event.action]}
            <span className="ml-2 text-stone-500" title={formatDateTime(event.createdAt)}>
              {timeAgo(event.createdAt)}
            </span>
          </p>
          <p className="mt-1 flex items-center gap-2 text-xs text-stone-500">
            <StatusBadge status={event.fromStatus} /> → <StatusBadge status={event.toStatus} />
          </p>
          {event.comment && <blockquote className="margin-note mt-2">{event.comment}</blockquote>}
        </li>
      ))}
    </ol>
  );
}
