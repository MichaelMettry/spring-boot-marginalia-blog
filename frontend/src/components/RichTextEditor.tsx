import { Button } from "@nextui-org/react";
import { EditorContent, useEditor, type Editor } from "@tiptap/react";
import StarterKit from "@tiptap/starter-kit";
import Link from "@tiptap/extension-link";
import {
  Bold,
  Code2,
  Heading2,
  Heading3,
  Italic,
  Link as LinkIcon,
  List,
  ListOrdered,
  Minus,
  Quote,
  Redo2,
  Strikethrough,
  Undo2,
  type LucideIcon,
} from "lucide-react";

interface RichTextEditorProps {
  /** HTML shown when the editor is created. Later changes are reported through onChange only. */
  initialHtml: string;
  onChange: (html: string) => void;
}

interface ToolbarItem {
  label: string;
  icon: LucideIcon;
  isActive: (editor: Editor) => boolean;
  run: (editor: Editor) => void;
}

function setLink(editor: Editor) {
  const previous = editor.getAttributes("link").href as string | undefined;
  const url = window.prompt("Link address (leave empty to remove the link)", previous ?? "https://");
  if (url === null) {
    return;
  }
  if (url.trim() === "") {
    editor.chain().focus().extendMarkRange("link").unsetLink().run();
    return;
  }
  editor.chain().focus().extendMarkRange("link").setLink({ href: url.trim() }).run();
}

// The tags here are the ones the server sanitizer and the reader allow; nothing else can be produced.
const TOOLBAR: ToolbarItem[] = [
  { label: "Bold", icon: Bold, isActive: (e) => e.isActive("bold"), run: (e) => e.chain().focus().toggleBold().run() },
  { label: "Italic", icon: Italic, isActive: (e) => e.isActive("italic"), run: (e) => e.chain().focus().toggleItalic().run() },
  { label: "Strikethrough", icon: Strikethrough, isActive: (e) => e.isActive("strike"), run: (e) => e.chain().focus().toggleStrike().run() },
  { label: "Heading", icon: Heading2, isActive: (e) => e.isActive("heading", { level: 2 }), run: (e) => e.chain().focus().toggleHeading({ level: 2 }).run() },
  { label: "Subheading", icon: Heading3, isActive: (e) => e.isActive("heading", { level: 3 }), run: (e) => e.chain().focus().toggleHeading({ level: 3 }).run() },
  { label: "Bulleted list", icon: List, isActive: (e) => e.isActive("bulletList"), run: (e) => e.chain().focus().toggleBulletList().run() },
  { label: "Numbered list", icon: ListOrdered, isActive: (e) => e.isActive("orderedList"), run: (e) => e.chain().focus().toggleOrderedList().run() },
  { label: "Quote", icon: Quote, isActive: (e) => e.isActive("blockquote"), run: (e) => e.chain().focus().toggleBlockquote().run() },
  { label: "Code block", icon: Code2, isActive: (e) => e.isActive("codeBlock"), run: (e) => e.chain().focus().toggleCodeBlock().run() },
  { label: "Link", icon: LinkIcon, isActive: (e) => e.isActive("link"), run: setLink },
  { label: "Divider", icon: Minus, isActive: () => false, run: (e) => e.chain().focus().setHorizontalRule().run() },
  { label: "Undo", icon: Undo2, isActive: () => false, run: (e) => e.chain().focus().undo().run() },
  { label: "Redo", icon: Redo2, isActive: () => false, run: (e) => e.chain().focus().redo().run() },
];

export function RichTextEditor({ initialHtml, onChange }: RichTextEditorProps) {
  const editor = useEditor({
    extensions: [
      StarterKit.configure({ heading: { levels: [2, 3] } }),
      Link.configure({ openOnClick: false, autolink: true, protocols: ["http", "https", "mailto"] }),
    ],
    content: initialHtml,
    onUpdate: ({ editor: current }) => onChange(current.getHTML()),
    editorProps: {
      attributes: {
        class:
          "prose prose-lg prose-stone max-w-none min-h-[22rem] px-5 py-4 font-serif focus:outline-none prose-headings:font-serif prose-pre:bg-stone-900 prose-pre:text-stone-100",
        "aria-label": "Post content",
      },
    },
  });

  if (!editor) {
    return null;
  }

  return (
    <div className="rounded-large border border-stone-300 bg-white">
      <div role="toolbar" aria-label="Formatting" className="flex flex-wrap gap-1 border-b border-stone-200 p-2">
        {TOOLBAR.map((item) => {
          const Icon = item.icon;
          return (
            <Button
              key={item.label}
              isIconOnly
              size="sm"
              aria-label={item.label}
              title={item.label}
              color={item.isActive(editor) ? "primary" : "default"}
              variant={item.isActive(editor) ? "solid" : "light"}
              onPress={() => item.run(editor)}
            >
              <Icon size={16} />
            </Button>
          );
        })}
      </div>
      <EditorContent editor={editor} />
    </div>
  );
}
