package dev.lastro.documents;

import dev.lastro.web.BadUpload;

import java.util.List;

final class PreparedDocument {

    final int characters;
    final List<String> parts;

    private PreparedDocument(int characters, List<String> parts) {
        this.characters = characters;
        this.parts = parts;
    }

    static PreparedDocument from(TextChunker chunker, String text) {
        String cleaned = text == null ? "" : text.trim();
        if (cleaned.isEmpty()) {
            throw new BadUpload("O documento não tem texto.");
        }
        List<String> parts = chunker.split(cleaned);
        if (parts.isEmpty()) {
            throw new BadUpload("O documento não tem texto.");
        }
        return new PreparedDocument(cleaned.length(), List.copyOf(parts));
    }
}
