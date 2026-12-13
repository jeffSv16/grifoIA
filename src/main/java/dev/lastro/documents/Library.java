package dev.lastro.documents;

import java.util.List;
import java.util.Optional;

public interface Library {

    StoredDocument add(String title, String sourceName, String text);

    List<StoredDocument> list();

    Optional<StoredDocument> find(String id);

    List<Chunk> chunksOf(String documentId);

    List<Chunk> search(String question, int limit);

    List<Chunk> recentChunks(int limit);

    boolean remove(String id);
}
