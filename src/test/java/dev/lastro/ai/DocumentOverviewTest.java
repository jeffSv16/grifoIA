package dev.lastro.ai;

import dev.lastro.documents.Chunk;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentOverviewTest {

    @Test
    void describesACurriculumInNaturalLanguage() {
        Chunk chunk = new Chunk(
                "c1",
                "d1",
                "curriculo-jeferson-vasselai-atualizado",
                "Jeferson Vasselai Desenvolvedor Full Stack | Desenvolvedor .NET / C# | Engenheiro de Software Brusque/SC",
                0
        );

        String answer = DocumentOverview.describe(chunk);

        assertThat(answer).startsWith("É um currículo de Jeferson Vasselai");
        assertThat(answer).containsIgnoringCase("desenvolvedor");
        assertThat(answer).doesNotContain("curriculo-jeferson");
        assertThat(answer).doesNotContain("É o documento");
    }

    @Test
    void describesAContractWithoutFilename() {
        Chunk chunk = new Chunk(
                "c1",
                "d1",
                "contrato-x",
                "O prazo de pagamento do contrato é de trinta dias após a entrega.",
                0
        );

        String answer = DocumentOverview.describe(chunk);

        assertThat(answer).startsWith("É um contrato");
        assertThat(answer).doesNotContain("contrato-x");
    }
}
