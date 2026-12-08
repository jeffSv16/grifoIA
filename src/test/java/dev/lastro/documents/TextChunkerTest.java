package dev.lastro.documents;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TextChunkerTest {

    private final TextChunker chunker = new TextChunker(40, 10);

    @Test
    void keepsShortTextAsOneChunk() {
        assertThat(chunker.split("O prazo de pagamento é de trinta dias.")).containsExactly(
                "O prazo de pagamento é de trinta dias."
        );
    }

    @Test
    void splitsLongTextAndOverlapsTheTail() {
        String text = "alfa bravo charlie delta echo foxtrot golf hotel india juliet kilo lima";

        var parts = chunker.split(text);

        assertThat(parts).hasSizeGreaterThan(1);
        assertThat(String.join(" ", parts)).contains("alfa");
        assertThat(String.join(" ", parts)).contains("lima");
        assertThat(parts.get(1)).contains(tail(parts.get(0)));
    }

    private static String tail(String part) {
        String trimmed = part.trim();
        return trimmed.substring(Math.max(0, trimmed.length() - 8));
    }
}
