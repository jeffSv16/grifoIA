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

    /** Recorta em volta da resposta, pra citação não mostrar outro trecho. */
    public static String around(String text, String needle, int max) {
        String normalized = text == null ? "" : text.replaceAll("\\s+", " ").trim();
        if (normalized.isEmpty()) {
            return "";
        }
        if (needle == null || needle.isBlank()) {
            return excerpt(normalized, max);
        }
        String probe = needle.replaceAll("\\s+", " ").trim().replaceAll("[.!?]$", "");
        int at = indexIgnoreCase(normalized, probe);
        if (at < 0 && probe.length() > 40) {
            at = indexIgnoreCase(normalized, probe.substring(0, 40));
        }
        if (at < 0) {
            return excerpt(normalized, max);
        }
        int radius = Math.max(40, max / 2);
        int start = Math.max(0, at - radius / 3);
        int end = Math.min(normalized.length(), at + probe.length() + radius);
        String slice = normalized.substring(start, end).trim();
        if (start > 0) {
            slice = "…" + slice;
        }
        if (end < normalized.length()) {
            slice = slice + "…";
        }
        return excerpt(slice, max);
    }

    private static int indexIgnoreCase(String haystack, String needle) {
        return haystack.toLowerCase().indexOf(needle.toLowerCase());
    }
}
