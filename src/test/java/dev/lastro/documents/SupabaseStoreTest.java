package dev.lastro.documents;

import dev.lastro.ai.EmbeddingPort;
import dev.lastro.ai.FixedEmbedding;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.net.ServerSocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SupabaseStoreTest {

    private static final EmbeddedPostgres postgres = start();

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @TestConfiguration
    static class Embeddings {
        @Bean
        EmbeddingPort embeddingPort() {
            return new FixedEmbedding();
        }
    }

    @AfterAll
    static void stop() throws IOException {
        postgres.close();
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.autoconfigure.exclude", () -> "");
        registry.add("lastro.store", () -> "supabase");
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.datasource.url", () -> postgres.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "");
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    }

    @Test
    void nearestVectorWinsWhenTheWordsDoNotOverlap() throws Exception {
        upload("Vencimento", "O vencimento ocorre em trinta dias apos a entrega.");
        upload("Penalidade", "A penalidade contratual e discutida neste anexo.");

        Long embedded = jdbc.sql("select count(*) from chunk where embedding is not null").query(Long.class).single();
        assertThat(embedded).isEqualTo(2L);

        mvc.perform(post("/api/asks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"qual o prazo combinado\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ANSWERED"))
                .andExpect(jsonPath("$.citations[0].documentTitle").value("Vencimento"));
    }

    private void upload(String title, String text) throws Exception {
        String body = "{\"title\":\"" + title + "\",\"text\":\"" + text + "\"}";
        mvc.perform(post("/api/documents/text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.chunkCount").value(1));
    }

    private static EmbeddedPostgres start() {
        try {
            int port;
            try (ServerSocket socket = new ServerSocket(0)) {
                port = socket.getLocalPort();
            }
            EmbeddedPostgres database = EmbeddedPostgres.builder().setPort(port).start();
            PgvectorInstall.intoEmbeddedPostgres();
            return database;
        } catch (IOException exception) {
            throw new IllegalStateException("Não consegui subir o Postgres de teste.", exception);
        }
    }
}
