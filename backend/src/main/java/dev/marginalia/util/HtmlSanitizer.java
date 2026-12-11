package dev.marginalia.util;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Safelist;

/**
 * Server-side allow-list for the rich text the editor produces. The browser sanitizes again before rendering,
 * but stored content should never depend on every client doing the right thing.
 */
public final class HtmlSanitizer {

    private static final Safelist SAFELIST = new Safelist()
            .addTags("p", "br", "hr", "strong", "b", "em", "i", "u", "s",
                    "h1", "h2", "h3", "h4", "ul", "ol", "li", "blockquote", "pre", "code", "a")
            .addAttributes("a", "href", "title")
            .addProtocols("a", "href", "http", "https", "mailto")
            .addEnforcedAttribute("a", "rel", "noopener noreferrer nofollow");

    private HtmlSanitizer() {
    }

    public static String clean(String html) {
        if (html == null) {
            return "";
        }
        return Jsoup.clean(html, "", SAFELIST, new Document.OutputSettings().prettyPrint(false));
    }
}
