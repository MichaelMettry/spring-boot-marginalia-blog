import { useMemo, useState, type FormEvent } from "react";
import { Button, Input, Select, SelectItem } from "@nextui-org/react";
import type { ApiError, Category, PostInput, Tag } from "../services/apiService";
import { RichTextEditor } from "./RichTextEditor";

interface PostFormProps {
  initial?: PostInput;
  categories: Category[];
  tags: Tag[];
  submitLabel: string;
  /** The last error from the server, shown next to the fields it is about. */
  error?: ApiError | null;
  onSubmit: (input: PostInput) => Promise<void>;
  /** Creates tags that do not exist yet and returns them (existing ones are reused by the server). */
  onCreateTags: (names: string[]) => Promise<Tag[]>;
}

const EMPTY: PostInput = { title: "", content: "", categoryId: "", tagIds: [] };

function selectedKeys(keys: unknown): string[] {
  return keys === "all" ? [] : Array.from(keys as Set<string>);
}

export function PostForm({ initial = EMPTY, categories, tags, submitLabel, error, onSubmit, onCreateTags }: PostFormProps) {
  const [title, setTitle] = useState(initial.title);
  const [content, setContent] = useState(initial.content);
  const [categoryId, setCategoryId] = useState(initial.categoryId);
  const [tagIds, setTagIds] = useState<string[]>(initial.tagIds);
  const [createdTags, setCreatedTags] = useState<Tag[]>([]);
  const [newTag, setNewTag] = useState("");
  const [tagError, setTagError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const allTags = useMemo(() => {
    const known = new Set(tags.map((tag) => tag.id));
    return [...tags, ...createdTags.filter((tag) => !known.has(tag.id))];
  }, [tags, createdTags]);

  const addTag = async () => {
    const name = newTag.trim();
    if (!name) {
      return;
    }
    setTagError(null);
    try {
      const created = await onCreateTags([name]);
      setCreatedTags((previous) => [...previous, ...created]);
      setTagIds((previous) => Array.from(new Set([...previous, ...created.map((tag) => tag.id)])));
      setNewTag("");
    } catch (failure) {
      setTagError(failure instanceof Error ? failure.message : "Could not add the tag");
    }
  };

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setSubmitting(true);
    try {
      await onSubmit({ title, content, categoryId, tagIds });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-6" noValidate>
      <Input
        label="Title"
        value={title}
        onValueChange={setTitle}
        isRequired
        isInvalid={Boolean(error?.fieldMessage("title"))}
        errorMessage={error?.fieldMessage("title")}
        size="lg"
        classNames={{ input: "font-serif text-xl" }}
      />

      <div className="grid gap-4 sm:grid-cols-2">
        <Select
          label="Category"
          isRequired
          selectedKeys={categoryId ? new Set([categoryId]) : new Set<string>()}
          onSelectionChange={(keys) => setCategoryId(selectedKeys(keys)[0] ?? "")}
          isInvalid={Boolean(error?.fieldMessage("categoryId"))}
          errorMessage={error?.fieldMessage("categoryId")}
        >
          {categories.map((category) => (
            <SelectItem key={category.id}>{category.name}</SelectItem>
          ))}
        </Select>

        <Select
          label="Tags"
          selectionMode="multiple"
          selectedKeys={new Set(tagIds)}
          onSelectionChange={(keys) => setTagIds(selectedKeys(keys))}
          isInvalid={Boolean(error?.fieldMessage("tagIds"))}
          errorMessage={error?.fieldMessage("tagIds")}
        >
          {allTags.map((tag) => (
            <SelectItem key={tag.id}>{tag.name}</SelectItem>
          ))}
        </Select>
      </div>

      <div className="flex items-start gap-2">
        <Input
          size="sm"
          label="Add a new tag"
          value={newTag}
          onValueChange={setNewTag}
          isInvalid={tagError !== null}
          errorMessage={tagError}
          onKeyDown={(event) => {
            if (event.key === "Enter") {
              event.preventDefault();
              void addTag();
            }
          }}
        />
        <Button size="lg" variant="flat" onPress={() => void addTag()} isDisabled={!newTag.trim()}>
          Add
        </Button>
      </div>

      <div>
        <RichTextEditor initialHtml={initial.content} onChange={setContent} />
        {error?.fieldMessage("content") && <p className="mt-1 text-sm text-danger">{error.fieldMessage("content")}</p>}
      </div>

      {error && error.errors.length === 0 && (
        <p role="alert" className="margin-note not-italic">
          {error.message}
        </p>
      )}

      <div className="flex justify-end">
        <Button type="submit" color="primary" size="lg" isLoading={submitting}>
          {submitLabel}
        </Button>
      </div>
    </form>
  );
}
