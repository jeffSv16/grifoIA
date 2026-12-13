package dev.lastro.usage;

import dev.lastro.ask.AskStatus;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "lastro", name = "store", havingValue = "supabase")
public class PostgresUsageStore implements UsageStore {

    private final JdbcClient jdbc;

    public PostgresUsageStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void add(UsageEntry entry) {
        jdbc.sql("""
                        insert into usage_entry
                        (id, at, status, provider, prompt_version, citation_count, prompt_tokens, completion_tokens)
                        values (:id, :at, :status, :provider, :promptVersion, :citationCount, :promptTokens, :completionTokens)
                        """)
                .param("id", UUID.randomUUID())
                .param("at", OffsetDateTime.ofInstant(entry.at(), ZoneOffset.UTC))
                .param("status", entry.status().name())
                .param("provider", entry.provider())
                .param("promptVersion", entry.promptVersion())
                .param("citationCount", entry.citationCount())
                .param("promptTokens", entry.promptTokens())
                .param("completionTokens", entry.completionTokens())
                .update();
    }

    @Override
    public List<UsageEntry> recent() {
        return jdbc.sql("""
                        select at, status, provider, prompt_version, citation_count, prompt_tokens, completion_tokens
                        from usage_entry
                        order by at desc
                        limit 50
                        """)
                .query(this::map)
                .list();
    }

    @Override
    public long tokensSince(Instant start) {
        Long total = jdbc.sql("""
                        select coalesce(sum(coalesce(prompt_tokens, 0) + coalesce(completion_tokens, 0)), 0)
                        from usage_entry
                        where at >= :start
                        """)
                .param("start", OffsetDateTime.ofInstant(start, ZoneOffset.UTC))
                .query(Long.class)
                .single();
        return total == null ? 0L : total;
    }

    private UsageEntry map(ResultSet rs, int rowNum) throws SQLException {
        OffsetDateTime at = rs.getObject("at", OffsetDateTime.class);
        Integer prompt = (Integer) rs.getObject("prompt_tokens");
        Integer completion = (Integer) rs.getObject("completion_tokens");
        return new UsageEntry(
                at.toInstant(),
                AskStatus.valueOf(rs.getString("status")),
                rs.getString("provider"),
                rs.getString("prompt_version"),
                rs.getInt("citation_count"),
                prompt,
                completion
        );
    }
}
