package dev.lastro.documents;

import dev.lastro.web.BadUpload;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
public class InMemoryLibrary implements Library {

    private final TextChunker chunker;
    private final LexicalRanker ranker;
    private final Object lock = new Object();
    private final Map<String, StoredDocument> documents = new LinkedHashMap<>();
    private final Map<String, List<Chunk>> chunksByDocument = new LinkedHashMap<>();
    private final List<Chunk> allChunks = new ArrayList<>();

    public InMemoryLibrary(TextChunker chunker, LexicalRanker ranker) {
        this.chunker = chunker;
        this.ranker = ranker;
    }

    @Override
    public StoredDocument add(String title, String sourceName, String text) {
        String cleaned = text == null ? "" : text.trim();
        if (cleaned.isEmpty()) {
            throw new BadUpload("O documento não tem texto.");
        }
        List<String> parts = chunker.split(cleaned);
        if (parts.isEmpty()) {
            throw new BadUpload("O documento não tem texto.");
        }

        String documentId = UUID.randomUUID().toString();
        List<Chunk> chunks = new ArrayList<>();
        for (int index = 0; index < parts.size(); index++) {
            chunks.add(new Chunk(UUID.randomUUID().toString(), documentId, title, parts.get(index), index));
        }
        StoredDocument document = new StoredDocument(
                documentId,
                title,
                sourceName,
                cleaned.length(),
                chunks.size(),
                Instant.now()
        );
        synchronized (lock) {
            documents.put(documentId, document);
            chunksByDocument.put(documentId, List.copyOf(chunks));
            allChunks.addAll(chunks);
        }
        return document;
    }

    @Override
    public List<StoredDocument> list() {
        synchronized (lock) {
            return List.copyOf(documents.values());
        }
    }

    @Override
    public Optional<StoredDocument> find(String id) {
        synchronized (lock) {
            return Optional.ofNullable(documents.get(id));
        }
    }

    @Override
    public List<Chunk> chunksOf(String documentId) {
        synchronized (lock) {
            return chunksByDocument.getOrDefault(documentId, List.of());
        }
    }

    @Override
    public List<Chunk> search(String question, int limit) {
        List<Chunk> snapshot;
        synchronized (lock) {
            snapshot = List.copyOf(allChunks);
        }
        return ranker.rank(question, snapshot, limit);
    }
}
