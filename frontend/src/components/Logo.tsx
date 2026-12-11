/** A page with a red margin rule: the notes-in-the-margin idea the app is named after. */
export function Logo({ className = "h-7 w-7" }: { className?: string }) {
  return (
    <svg viewBox="0 0 32 32" className={className} role="img" aria-label="Marginalia logo">
      <rect x="3" y="2" width="26" height="28" rx="4" className="fill-background stroke-primary" strokeWidth="2" />
      <line x1="10" y1="2" x2="10" y2="30" className="stroke-secondary" strokeWidth="2" />
      <line x1="14" y1="10" x2="25" y2="10" className="stroke-primary" strokeWidth="2" strokeLinecap="round" />
      <line x1="14" y1="16" x2="25" y2="16" className="stroke-primary" strokeWidth="2" strokeLinecap="round" />
      <line x1="14" y1="22" x2="21" y2="22" className="stroke-primary" strokeWidth="2" strokeLinecap="round" />
    </svg>
  );
}
