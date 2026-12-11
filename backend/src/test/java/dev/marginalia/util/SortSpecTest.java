package dev.marginalia.util;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SortSpecTest {

    private static final Set<String> ALLOWED = Set.of("createdAt", "publishedAt", "title");
    private static final SortSpec FALLBACK = new SortSpec("publishedAt", false);

    @Test
    void missingOrBlankFallsBack() {
        assertThat(SortSpec.parse(null, ALLOWED, FALLBACK)).isEqualTo(FALLBACK);
        assertThat(SortSpec.parse("  ", ALLOWED, FALLBACK)).isEqualTo(FALLBACK);
    }

    @Test
    void propertyAloneSortsAscending() {
        assertThat(SortSpec.parse("title", ALLOWED, FALLBACK)).isEqualTo(new SortSpec("title", true));
    }

    @Test
    void directionIsCaseInsensitive() {
        assertThat(SortSpec.parse("createdAt,DESC", ALLOWED, FALLBACK)).isEqualTo(new SortSpec("createdAt", false));
        assertThat(SortSpec.parse("createdAt, asc", ALLOWED, FALLBACK)).isEqualTo(new SortSpec("createdAt", true));
    }

    @Test
    void unknownPropertiesAreRejected() {
        assertThatThrownBy(() -> SortSpec.parse("password", ALLOWED, FALLBACK))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Cannot sort by 'password'");
        assertThatThrownBy(() -> SortSpec.parse("title;drop table posts", ALLOWED, FALLBACK))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void unknownDirectionsAreRejected() {
        assertThatThrownBy(() -> SortSpec.parse("title,sideways", ALLOWED, FALLBACK))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("asc");
    }
}
