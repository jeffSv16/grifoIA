package dev.lastro.documents;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RecentChunksTest {

    @Test
    void prefersTheNewestDocumentFromTheBeginning() {
        InMemoryLibrary library = new InMemoryLibrary(new TextChunker(800, 120), new LexicalRanker());
        library.add("Contrato", "texto", "O prazo de pagamento do contrato é de trinta dias após a entrega.");
        library.add(
                "Curriculo",
                "pdf",
                "Jeferson Vasselai. Desenvolvedor Full Stack. Experiência com .NET e Azure."
        );

        Chunk first = library.recentChunks(2).getFirst();

        assertThat(first.documentTitle()).isEqualTo("Curriculo");
        assertThat(first.text()).contains("Jeferson");
    }
}
