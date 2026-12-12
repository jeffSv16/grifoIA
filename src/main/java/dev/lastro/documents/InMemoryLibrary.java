package dev.lastro.documents;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "lastro", name = "store", havingValue = "memory", matchIfMissing = true)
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
        PreparedDocument prepared = PreparedDocument.from(chunker, text);
        List<String> parts = prepared.parts;

        String documentId = UUID.randomUUID().toString();
        List<Chunk> chunks = new ArrayList<>();
        for (int index = 0; index < parts.size(); index++) {
            chunks.add(new Chunk(UUID.randomUUID().toString(), documentId, title, parts.get(index), index));
        }
        StoredDocument document = new StoredDocument(
                documentId,
                title,
                sourceName,
                prepared.characters,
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

    @Override
    public List<Chunk> recentChunks(int limit) {
        if (limit < 1) {
            return List.of();
        }
        synchronized (lock) {
            List<StoredDocument> newestFirst = documents.values().stream()
                    .sorted((left, right) -> right.createdAt().compareTo(left.createdAt()))
                    .toList();
            List<Chunk> selected = new ArrayList<>();
            for (StoredDocument document : newestFirst) {
                List<Chunk> chunks = chunksByDocument.getOrDefault(document.id(), List.of());
                for (Chunk chunk : chunks) {
                    selected.add(chunk);
                    if (selected.size() >= limit) {
                        return List.copyOf(selected);
                    }
                }
            }
            return List.copyOf(selected);
        }
    }

    @Override
    public boolean remove(String id) {
        synchronized (lock) {
            StoredDocument removed = documents.remove(id);
            if (removed == null) {
                return false;
            }
            chunksByDocument.remove(id);
            allChunks.removeIf(chunk -> chunk.documentId().equals(id));
            return true;
        }
    }
}
