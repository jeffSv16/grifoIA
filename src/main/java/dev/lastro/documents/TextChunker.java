package dev.lastro.documents;

import java.util.ArrayList;
import java.util.List;

public final class TextChunker {

    private final int maxCharacters;
    private final int overlap;

    public TextChunker(int maxCharacters, int overlap) {
        if (maxCharacters < 1) {
            throw new IllegalArgumentException("maxCharacters");
        }
        if (overlap < 0 || overlap >= maxCharacters) {
            throw new IllegalArgumentException("overlap");
        }
        this.maxCharacters = maxCharacters;
        this.overlap = overlap;
    }

    public List<String> split(String text) {
        String normalized = text.replace("\r\n", "\n").trim();
        if (normalized.isEmpty()) {
            return List.of();
        }
        if (normalized.length() <= maxCharacters) {
            return List.of(normalized);
        }

        List<String> parts = new ArrayList<>();
        int start = 0;
        while (start < normalized.length()) {
            int end = Math.min(start + maxCharacters, normalized.length());
            if (end < normalized.length()) {
                int breakAt = normalized.lastIndexOf('\n', end);
                if (breakAt <= start) {
                    breakAt = normalized.lastIndexOf(' ', end);
                }
                if (breakAt > start) {
                    end = breakAt;
                }
            }
            String piece = normalized.substring(start, end).trim();
            if (!piece.isEmpty()) {
                parts.add(piece);
            }
            if (end >= normalized.length()) {
                break;
            }
            int next = end - overlap;
            if (next <= start) {
                next = end;
            }
            start = next;
        }
        return List.copyOf(parts);
    }
}
