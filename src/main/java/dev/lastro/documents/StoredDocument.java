package dev.lastro.documents;

import java.time.Instant;

public record StoredDocument(
        String id,
        String title,
        String sourceName,
        int characters,
        int chunkCount,
        Instant createdAt
) {
}
