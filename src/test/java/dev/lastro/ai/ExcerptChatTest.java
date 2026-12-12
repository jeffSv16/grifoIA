package dev.lastro.ai;

import dev.lastro.documents.Chunk;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExcerptChatTest {

    @Test
    void answersWithTheSentenceThatMatchesTheQuestion() {
        String text = """
                Este anexo trata de multas e avisos gerais.
                O prazo de pagamento do contrato é de trinta dias após a entrega.
                A entrega deve ser agendada com o almoxarifado.
                """;

        String answer = ExcerptChat.bestSentence("Qual é o prazo de pagamento?", text);

        assertThat(answer).containsIgnoringCase("trinta dias");
        assertThat(answer).doesNotContain("almoxarifado");
        assertThat(answer).doesNotContain("No documento");
    }

    @Test
    void answersWhatTheDocumentIsAbout() {
        Chunk chunk = new Chunk(
                "c1",
                "d1",
                "Contrato",
                "O prazo de pagamento do contrato é de trinta dias após a entrega.",
                0
        );

        String answer = ExcerptChat.compose("O pdf é o que?", chunk);

        assertThat(answer).startsWith("É um contrato");
        assertThat(answer).containsIgnoringCase("trinta dias");
        assertThat(answer).doesNotContain("É o documento");
    }
}

