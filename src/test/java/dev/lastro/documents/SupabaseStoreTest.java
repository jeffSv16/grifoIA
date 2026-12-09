package dev.lastro.documents;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.net.ServerSocket;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
    void documentStaysInPostgresAndTheAskCitesIt() throws Exception {
        mvc.perform(post("/api/documents/text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Contrato","text":"O prazo de pagamento do contrato e de trinta dias apos a entrega."}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.chunkCount").value(1));

        Long documents = jdbc.sql("select count(*) from document").query(Long.class).single();
        org.assertj.core.api.Assertions.assertThat(documents).isEqualTo(1);

        mvc.perform(get("/api/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Contrato"));

        mvc.perform(post("/api/asks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Qual e o prazo de pagamento do contrato?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ANSWERED"))
                .andExpect(jsonPath("$.citations[0].documentTitle").value("Contrato"));
    }

    private static EmbeddedPostgres start() {
        try {
            int port;
            try (ServerSocket socket = new ServerSocket(0)) {
                port = socket.getLocalPort();
            }
            return EmbeddedPostgres.builder().setPort(port).start();
        } catch (IOException exception) {
            throw new IllegalStateException("Não consegui subir o Postgres de teste.", exception);
        }
    }
}
