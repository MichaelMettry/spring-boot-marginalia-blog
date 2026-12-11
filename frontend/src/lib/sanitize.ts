import DOMPurify from "dompurify";

// Mirrors the server-side allow-list, so what the API stores is exactly what the browser is willing to render.
const ALLOWED_TAGS = [
  "p", "br", "hr", "strong", "b", "em", "i", "u", "s",
  "h1", "h2", "h3", "h4", "ul", "ol", "li", "blockquote", "pre", "code", "a",
];
const ALLOWED_ATTR = ["href", "title", "rel", "target"];

let hookInstalled = false;

function installLinkHook(): void {
  if (hookInstalled) {
    return;
  }
  DOMPurify.addHook("afterSanitizeAttributes", (node) => {
    if (node instanceof HTMLAnchorElement && node.hasAttribute("href")) {
      node.setAttribute("rel", "noopener noreferrer nofollow");
      node.setAttribute("target", "_blank");
    }
  });
  hookInstalled = true;
}

export function sanitizeHtml(html: string): string {
  installLinkHook();
  return DOMPurify.sanitize(html, { ALLOWED_TAGS, ALLOWED_ATTR, ALLOW_DATA_ATTR: false });
}
