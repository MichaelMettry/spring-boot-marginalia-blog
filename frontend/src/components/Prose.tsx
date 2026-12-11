import { useMemo } from "react";
import { sanitizeHtml } from "../lib/sanitize";

/** Renders post HTML. It is sanitized here even though the server already did it. */
export function Prose({ html, className = "" }: { html: string; className?: string }) {
  const clean = useMemo(() => sanitizeHtml(html), [html]);
  return (
    <div
      className={`prose prose-lg prose-stone max-w-none font-serif prose-headings:font-serif prose-a:text-primary prose-blockquote:border-secondary prose-pre:bg-stone-900 prose-pre:text-stone-100 ${className}`}
      dangerouslySetInnerHTML={{ __html: clean }}
    />
  );
}
