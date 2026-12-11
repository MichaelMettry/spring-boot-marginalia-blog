package dev.marginalia.util;

import org.jsoup.Jsoup;

/** Helpers for turning rich-text HTML into plain text, excerpts and reading time. */
public final class TextUtils {

    private static final int WORDS_PER_MINUTE = 200;

    private TextUtils() {
    }

    public static String plainText(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        return Jsoup.parse(html).text().trim();
    }

    /** First {@code maxChars} characters of text, cut at a word boundary where possible. */
    public static String excerpt(String html, int maxChars) {
        String text = plainText(html);
        if (text.length() <= maxChars) {
            return text;
        }
        int cut = text.lastIndexOf(' ', maxChars);
        if (cut < maxChars / 2) {
            cut = maxChars;
        }
        return text.substring(0, cut).stripTrailing() + "…";
    }

    /** Whole minutes at 200 words per minute; 0 for empty content, otherwise at least 1. */
    public static int readingTimeMinutes(String html) {
        String text = plainText(html);
        if (text.isEmpty()) {
            return 0;
        }
        int words = text.split("\\s+").length;
        return Math.max(1, (int) Math.ceil(words / (double) WORDS_PER_MINUTE));
    }
}
