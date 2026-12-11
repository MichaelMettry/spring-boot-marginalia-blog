import { Chip } from "@nextui-org/react";
import { STATUS_COLOR, STATUS_LABEL } from "../lib/status";
import type { PostStatus } from "../services/apiService";

export function StatusBadge({ status, size = "sm" }: { status: PostStatus; size?: "sm" | "md" }) {
  return (
    <Chip size={size} variant="flat" color={STATUS_COLOR[status]}>
      {STATUS_LABEL[status]}
    </Chip>
  );
}
