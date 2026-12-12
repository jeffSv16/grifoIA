package dev.lastro.ai;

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
}
