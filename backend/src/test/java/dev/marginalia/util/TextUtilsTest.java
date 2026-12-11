package dev.marginalia.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TextUtilsTest {

    @Test
    void plainTextDropsTagsAndKeepsBlocksApart() {
        assertThat(TextUtils.plainText("<h2>Title</h2><p>Hello <strong>world</strong></p>")).isEqualTo("Title Hello world");
    }

    @Test
    void plainTextOfNothingIsEmpty() {
        assertThat(TextUtils.plainText(null)).isEmpty();
        assertThat(TextUtils.plainText("   ")).isEmpty();
    }

    @Test
    void shortTextIsReturnedAsIs() {
        assertThat(TextUtils.excerpt("<p>Short and sweet</p>", 100)).isEqualTo("Short and sweet");
    }

    @Test
    void longTextIsCutAtAWordBoundaryWithAnEllipsis() {
        String html = "<p>The quick brown fox jumps over the lazy dog and keeps running</p>";
        String excerpt = TextUtils.excerpt(html, 25);
        assertThat(excerpt).isEqualTo("The quick brown fox jumps…");
        assertThat(excerpt.length()).isLessThanOrEqualTo(26);
    }

    @Test
    void aLongWordWithoutSpacesIsStillCut() {
        String excerpt = TextUtils.excerpt("<p>" + "x".repeat(300) + "</p>", 50);
        assertThat(excerpt).isEqualTo("x".repeat(50) + "…");
    }

    @Test
    void readingTimeRoundsUpAtTwoHundredWordsPerMinute() {
        assertThat(TextUtils.readingTimeMinutes(null)).isEqualTo(0);
        assertThat(TextUtils.readingTimeMinutes("<p></p>")).isEqualTo(0);
        assertThat(TextUtils.readingTimeMinutes("<p>just a few words</p>")).isEqualTo(1);
        assertThat(TextUtils.readingTimeMinutes("<p>" + "word ".repeat(200) + "</p>")).isEqualTo(1);
        assertThat(TextUtils.readingTimeMinutes("<p>" + "word ".repeat(201) + "</p>")).isEqualTo(2);
    }

    @Test
    void markupDoesNotCountAsWords() {
        String markupHeavy = "<p><strong><em>one</em></strong></p>".repeat(150);
        assertThat(TextUtils.readingTimeMinutes(markupHeavy)).isEqualTo(1);
    }
}
