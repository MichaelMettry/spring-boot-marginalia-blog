import { Pagination } from "@nextui-org/react";

/** Pages are zero-based in the API and one-based in the UI; this is the only place that converts. */
export function Pager({
  page,
  totalPages,
  onChange,
}: {
  page: number;
  totalPages: number;
  onChange: (zeroBasedPage: number) => void;
}) {
  if (totalPages <= 1) {
    return null;
  }
  return (
    <div className="mt-8 flex justify-center">
      <Pagination showControls color="primary" total={totalPages} page={page + 1} onChange={(next) => onChange(next - 1)} />
    </div>
  );
}
