import { useState } from "react";
import {
  Button,
  Input,
  Modal,
  ModalBody,
  ModalContent,
  ModalFooter,
  ModalHeader,
  Textarea,
} from "@nextui-org/react";
import { ACTION_COLOR, ACTION_LABEL } from "../lib/status";
import { toLocalInputValue } from "../lib/format";
import { apiService, toApiError, type Post, type WorkflowAction } from "../services/apiService";

interface ModalConfig {
  title: string;
  commentLabel: string;
  commentRequired: boolean;
  canSchedule: boolean;
  confirmLabel: string;
}

/** Actions that need a note or a publish date go through a dialog; the rest are a single click. */
const MODAL_ACTIONS: Partial<Record<WorkflowAction, ModalConfig>> = {
  SUBMIT: {
    title: "Submit for review",
    commentLabel: "Note for the editor (optional)",
    commentRequired: false,
    canSchedule: false,
    confirmLabel: "Submit",
  },
  REQUEST_CHANGES: {
    title: "Request changes",
    commentLabel: "What needs to change?",
    commentRequired: true,
    canSchedule: false,
    confirmLabel: "Send feedback",
  },
  APPROVE: {
    title: "Approve this post",
    commentLabel: "Comment for the author (optional)",
    commentRequired: false,
    canSchedule: true,
    confirmLabel: "Approve",
  },
  PUBLISH: {
    title: "Publish this post",
    commentLabel: "Comment (optional)",
    commentRequired: false,
    canSchedule: true,
    confirmLabel: "Publish",
  },
};

interface WorkflowPanelProps {
  post: Post;
  /** Receives the updated post after a successful transition. */
  onChange: (post: Post) => void;
}

/**
 * Buttons for exactly the actions the server says this viewer may take. The rules live in the backend
 * (PostWorkflow); the UI only renders what it is told, so the two cannot disagree.
 */
export function WorkflowPanel({ post, onChange }: WorkflowPanelProps) {
  const [pending, setPending] = useState<WorkflowAction | null>(null);
  const [comment, setComment] = useState("");
  const [publishAt, setPublishAt] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const actions = post.permissions.actions;
  if (actions.length === 0) {
    return null;
  }

  const config = pending ? MODAL_ACTIONS[pending] : undefined;

  const close = () => {
    setPending(null);
    setComment("");
    setPublishAt("");
    setError(null);
  };

  const run = async (action: WorkflowAction, options: { comment?: string; publishAt?: string } = {}) => {
    setBusy(true);
    setError(null);
    try {
      onChange(await apiService.transitionPost(post.id, action, options));
      close();
    } catch (failure) {
      setError(toApiError(failure).message);
    } finally {
      setBusy(false);
    }
  };

  const start = (action: WorkflowAction) => {
    if (MODAL_ACTIONS[action]) {
      setPending(action);
    } else {
      void run(action);
    }
  };

  const confirm = () => {
    if (!pending || !config) {
      return;
    }
    if (config.commentRequired && comment.trim() === "") {
      setError("Please write a short explanation first.");
      return;
    }
    void run(pending, {
      comment: comment.trim() || undefined,
      publishAt: publishAt ? new Date(publishAt).toISOString() : undefined,
    });
  };

  return (
    <section aria-label="Workflow actions" className="rounded-large border border-stone-200 bg-white/70 p-4">
      <div className="flex flex-wrap items-center gap-2">
        {actions.map((action) => (
          <Button
            key={action}
            size="sm"
            color={ACTION_COLOR[action]}
            variant={ACTION_COLOR[action] === "default" ? "bordered" : "solid"}
            isDisabled={busy}
            onPress={() => start(action)}
          >
            {ACTION_LABEL[action]}
          </Button>
        ))}
      </div>
      {error && !pending && (
        <p role="alert" className="mt-3 text-sm text-danger">
          {error}
        </p>
      )}

      <Modal isOpen={pending !== null && config !== undefined} onClose={close} placement="center">
        <ModalContent>
          <ModalHeader className="font-serif">{config?.title}</ModalHeader>
          <ModalBody>
            <Textarea
              label={config?.commentLabel}
              value={comment}
              onValueChange={setComment}
              minRows={3}
              isRequired={config?.commentRequired}
            />
            {config?.canSchedule && (
              <Input
                type="datetime-local"
                label="Publish at (leave empty to publish now)"
                labelPlacement="outside"
                placeholder=" "
                min={toLocalInputValue(new Date())}
                value={publishAt}
                onValueChange={setPublishAt}
              />
            )}
            {error && (
              <p role="alert" className="text-sm text-danger">
                {error}
              </p>
            )}
          </ModalBody>
          <ModalFooter>
            <Button variant="light" onPress={close} isDisabled={busy}>
              Cancel
            </Button>
            <Button color="primary" onPress={confirm} isLoading={busy}>
              {config?.confirmLabel}
            </Button>
          </ModalFooter>
        </ModalContent>
      </Modal>
    </section>
  );
}
