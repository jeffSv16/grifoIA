package dev.lastro.documents;

public final class TextSnippet {

    private TextSnippet() {
    }

    public static String excerpt(String text, int max) {
        String normalized = text.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= max) {
            return normalized;
        }
        return normalized.substring(0, max).trim() + "…";
    }
}
