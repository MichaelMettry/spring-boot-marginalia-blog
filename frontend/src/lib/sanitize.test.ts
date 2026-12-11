import { describe, expect, it } from "vitest";
import { sanitizeHtml } from "./sanitize";

describe("sanitizeHtml", () => {
  it("removes script elements", () => {
    expect(sanitizeHtml("<p>Hi</p><script>alert(1)</script>")).toBe("<p>Hi</p>");
  });

  it("removes inline event handlers", () => {
    expect(sanitizeHtml('<p onclick="steal()">Hi</p>')).toBe("<p>Hi</p>");
  });

  it("removes javascript: links but keeps their text", () => {
    const clean = sanitizeHtml('<a href="javascript:alert(1)">click me</a>');
    expect(clean).toContain("click me");
    expect(clean).not.toContain("javascript");
  });

  it("keeps the formatting the editor can produce", () => {
    const html =
      "<h2>Title</h2><p>Some <strong>bold</strong> and <em>italic</em> text</p><ul><li>one</li></ul>" +
      "<blockquote><p>quote</p></blockquote><pre><code>if (a &lt; b) {}</code></pre>";
    expect(sanitizeHtml(html)).toBe(html);
  });

  it("opens links safely in a new tab", () => {
    const clean = sanitizeHtml('<a href="https://example.com">x</a>');
    expect(clean).toContain('href="https://example.com"');
    expect(clean).toContain('rel="noopener noreferrer nofollow"');
    expect(clean).toContain('target="_blank"');
  });

  it("drops images, frames and unknown attributes", () => {
    expect(sanitizeHtml('<img src="x" onerror="alert(1)"><iframe src="//evil.example"></iframe>')).toBe("");
    expect(sanitizeHtml('<p style="color:red" data-x="1">Hi</p>')).toBe("<p>Hi</p>");
  });
});
