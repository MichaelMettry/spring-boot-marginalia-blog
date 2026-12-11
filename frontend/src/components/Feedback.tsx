import type { ReactNode } from "react";
import { Button, Spinner } from "@nextui-org/react";
import type { ApiError } from "../services/apiService";

export function PageSpinner({ label = "Loading…" }: { label?: string }) {
  return (
    <div className="flex justify-center py-20" role="status">
      <Spinner label={label} color="primary" />
    </div>
  );
}

export function ErrorNotice({ error, onRetry }: { error: ApiError | Error; onRetry?: () => void }) {
  return (
    <div role="alert" className="margin-note my-6 flex flex-wrap items-center justify-between gap-3 not-italic">
      <span>{error.message}</span>
      {onRetry && (
        <Button size="sm" variant="flat" color="secondary" onPress={onRetry}>
          Try again
        </Button>
      )}
    </div>
  );
}

export function EmptyState({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <div className="rounded-large border border-dashed border-stone-300 px-6 py-14 text-center">
      <p className="font-serif text-xl text-stone-700">{title}</p>
      {children && <div className="mt-2 text-stone-500">{children}</div>}
    </div>
  );
}
