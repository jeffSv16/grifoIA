package dev.lastro.documents;

import dev.lastro.ai.EmbeddingPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "lastro", name = "store", havingValue = "supabase")
public class PostgresLibrary implements Library {

    private final JdbcClient jdbc;
    private final TransactionTemplate transactions;
    private final TextChunker chunker;
    private final EmbeddingPort embeddings;

    public PostgresLibrary(
            JdbcClient jdbc,
            PlatformTransactionManager transactions,
            TextChunker chunker,
            EmbeddingPort embeddings
    ) {
        this.jdbc = jdbc;
        this.transactions = new TransactionTemplate(transactions);
        this.chunker = chunker;
        this.embeddings = embeddings;
    }

    @Override
    public StoredDocument add(String title, String sourceName, String text) {
        PreparedDocument prepared = PreparedDocument.from(chunker, text);
        List<float[]> vectors = embeddings.embedAll(prepared.parts);
        return transactions.execute(status -> insert(title, sourceName, prepared, vectors));
    }

    @Override
    public List<StoredDocument> list() {
        return jdbc.sql("""
                        select d.id, d.title, d.source_name, d.characters, d.created_at,
                               count(c.id) as chunk_count
                        from document d
                        left join chunk c on c.document_id = d.id
                        group by d.id
                        order by d.created_at
                        """)
                .query(PostgresLibrary::document)
                .list();
    }

    @Override
    public Optional<StoredDocument> find(String id) {
        Optional<UUID> documentId = parse(id);
        if (documentId.isEmpty()) {
            return Optional.empty();
        }
        return jdbc.sql("""
                        select d.id, d.title, d.source_name, d.characters, d.created_at,
                               count(c.id) as chunk_count
                        from document d
                        left join chunk c on c.document_id = d.id
                        where d.id = :id
                        group by d.id
                        """)
                .param("id", documentId.get())
                .query(PostgresLibrary::document)
                .optional();
    }

    @Override
    public List<Chunk> chunksOf(String documentId) {
        Optional<UUID> id = parse(documentId);
        if (id.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("""
                        select c.id, c.document_id, d.title, c.text, c.position
                        from chunk c
                        join document d on d.id = c.document_id
                        where c.document_id = :id
                        order by c.position
                        """)
                .param("id", id.get())
                .query(PostgresLibrary::chunk)
                .list();
    }

    @Override
    public List<Chunk> search(String question, int limit) {
        if (limit < 1 || question == null || question.isBlank()) {
            return List.of();
        }
        float[] vector = embeddings.embed(question);
        return jdbc.sql("""
                        select c.id, c.document_id, d.title, c.text, c.position
                        from chunk c
                        join document d on d.id = c.document_id
                        where c.embedding is not null
                        order by c.embedding <=> cast(:embedding as vector)
                        limit :limit
                        """)
                .param("embedding", VectorLiteral.format(vector))
                .param("limit", limit)
                .query(PostgresLibrary::chunk)
                .list();
    }

    @Override
    public List<Chunk> recentChunks(int limit) {
        if (limit < 1) {
            return List.of();
        }
        return jdbc.sql("""
                        select c.id, c.document_id, d.title, c.text, c.position
                        from chunk c
                        join document d on d.id = c.document_id
                        order by d.created_at desc, c.position
                        limit :limit
                        """)
                .param("limit", limit)
                .query(PostgresLibrary::chunk)
                .list();
    }

    @Override
    public boolean remove(String id) {
        Optional<UUID> documentId = parse(id);
        if (documentId.isEmpty()) {
            return false;
        }
        return Boolean.TRUE.equals(transactions.execute(status -> {
            jdbc.sql("delete from chunk where document_id = :id")
                    .param("id", documentId.get())
                    .update();
            int deleted = jdbc.sql("delete from document where id = :id")
                    .param("id", documentId.get())
                    .update();
            return deleted > 0;
        }));
    }

    private StoredDocument insert(String title, String sourceName, PreparedDocument prepared, List<float[]> vectors) {
        UUID documentId = UUID.randomUUID();
        Instant createdAt = Instant.now();
        jdbc.sql("""
                        insert into document (id, title, source_name, characters, created_at)
                        values (:id, :title, :sourceName, :characters, :createdAt)
                        """)
                .param("id", documentId)
                .param("title", title)
                .param("sourceName", sourceName)
                .param("characters", prepared.characters)
                .param("createdAt", OffsetDateTime.ofInstant(createdAt, ZoneOffset.UTC))
                .update();
        for (int index = 0; index < prepared.parts.size(); index++) {
            jdbc.sql("""
                            insert into chunk (id, document_id, position, text, embedding)
                            values (:id, :documentId, :position, :text, cast(:embedding as vector))
                            """)
                    .param("id", UUID.randomUUID())
                    .param("documentId", documentId)
                    .param("position", index)
                    .param("text", prepared.parts.get(index))
                    .param("embedding", VectorLiteral.format(vectors.get(index)))
                    .update();
        }
        return new StoredDocument(
                documentId.toString(),
                title,
                sourceName,
                prepared.characters,
                prepared.parts.size(),
                createdAt
        );
    }

    private static Optional<UUID> parse(String id) {
        try {
            return Optional.of(UUID.fromString(id));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private static StoredDocument document(ResultSet row, int ignored) throws SQLException {
        return new StoredDocument(
                row.getObject("id", UUID.class).toString(),
                row.getString("title"),
                row.getString("source_name"),
                row.getInt("characters"),
                row.getInt("chunk_count"),
                row.getObject("created_at", OffsetDateTime.class).toInstant()
        );
    }

    private static Chunk chunk(ResultSet row, int ignored) throws SQLException {
        return new Chunk(
                row.getObject("id", UUID.class).toString(),
                row.getObject("document_id", UUID.class).toString(),
                row.getString("title"),
                row.getString("text"),
                row.getInt("position")
        );
    }
}
