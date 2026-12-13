package dev.lastro.ask;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "lastro", name = "store", havingValue = "supabase")
public class PostgresAskHistoryStore implements AskHistoryStore {

    private final JdbcClient jdbc;

    public PostgresAskHistoryStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void add(AskHistoryEntry entry) {
        jdbc.sql("""
                        insert into ask_history
                        (id, at, question, status, answer, provider, reason, message)
                        values (:id, :at, :question, :status, :answer, :provider, :reason, :message)
                        """)
                .param("id", UUID.randomUUID())
                .param("at", OffsetDateTime.ofInstant(entry.at(), ZoneOffset.UTC))
                .param("question", entry.question())
                .param("status", entry.status().name())
                .param("answer", entry.answer())
                .param("provider", entry.provider())
                .param("reason", entry.reason())
                .param("message", entry.message())
                .update();
    }

    @Override
    public List<AskHistoryEntry> recent() {
        return jdbc.sql("""
                        select at, question, status, answer, provider, reason, message
                        from ask_history
                        order by at desc
                        limit 100
                        """)
                .query(this::map)
                .list();
    }

    private AskHistoryEntry map(ResultSet rs, int rowNum) throws SQLException {
        OffsetDateTime at = rs.getObject("at", OffsetDateTime.class);
        return new AskHistoryEntry(
                at.toInstant(),
                rs.getString("question"),
                AskStatus.valueOf(rs.getString("status")),
                rs.getString("answer"),
                rs.getString("provider"),
                rs.getString("reason"),
                rs.getString("message")
        );
    }
}
