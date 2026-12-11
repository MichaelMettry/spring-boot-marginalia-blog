package dev.marginalia.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HtmlSanitizerTest {

    @Test
    void removesScriptElements() {
        assertThat(HtmlSanitizer.clean("<p>Hi</p><script>alert(1)</script>")).isEqualTo("<p>Hi</p>");
    }

    @Test
    void removesEventHandlerAttributes() {
        assertThat(HtmlSanitizer.clean("<p onclick=\"steal()\">Hi</p>")).isEqualTo("<p>Hi</p>");
    }

    @Test
    void removesJavascriptLinksButKeepsTheText() {
        String cleaned = HtmlSanitizer.clean("<a href=\"javascript:alert(1)\">click me</a>");
        assertThat(cleaned).contains("click me");
        assertThat(cleaned).doesNotContain("javascript");
    }

    @Test
    void forcesSafeRelOnLinks() {
        String cleaned = HtmlSanitizer.clean("<a href=\"https://example.com\" rel=\"opener\">x</a>");
        assertThat(cleaned).contains("href=\"https://example.com\"");
        assertThat(cleaned).contains("rel=\"noopener noreferrer nofollow\"");
        assertThat(cleaned).doesNotContain("opener\"");
    }

    @Test
    void keepsTheFormattingTheEditorProduces() {
        String html = "<h2>Title</h2><p>Some <strong>bold</strong> and <em>italic</em> text</p>"
                + "<ul><li>one</li><li>two</li></ul><blockquote><p>quote</p></blockquote>"
                + "<pre><code>if (a &lt; b) {}</code></pre>";
        assertThat(HtmlSanitizer.clean(html)).isEqualTo(html);
    }

    @Test
    void dropsImagesAndFrames() {
        String cleaned = HtmlSanitizer.clean("<img src=x onerror=alert(1)><iframe src=\"//evil.example\"></iframe>");
        assertThat(cleaned.strip()).isEmpty();
    }

    @Test
    void nullBecomesEmpty() {
        assertThat(HtmlSanitizer.clean(null)).isEmpty();
    }
}
