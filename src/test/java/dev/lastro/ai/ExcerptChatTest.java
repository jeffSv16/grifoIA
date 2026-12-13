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

    @Test
    void doesNotTreatSpecificOQueQuestionsAsOverview() {
        assertThat(ExcerptChat.overviewQuestion("Ele é formado no que?")).isFalse();
        assertThat(ExcerptChat.overviewQuestion("Do que se trata?")).isTrue();
        assertThat(ExcerptChat.overviewQuestion("o pdf se trata?")).isTrue();
    }

    @Test
    void answersGraduationFromTheCurriculum() {
        Chunk chunk = new Chunk(
                "c1",
                "d1",
                "curriculo-jeferson",
                """
                        04 PROJETOS EM DESTAQUE
                        Casal Bank — projeto em desenvolvimento
                        05 FORMAÇÃO ACADÊMICA
                        Bacharelado em Sistemas de Informação — UNIFEBE (cursando)
                        Técnico em Desenvolvimento de Sistemas — SENAI
                        Operador de Tecnologia — Visual Treinamentos (03/2018 — 05/2019, concluído)
                        06 QUALIFICAÇÕES ADICIONAIS
                        """,
                0
        );

        String answer = ExcerptChat.compose("Ele é formado no que?", chunk);

        assertThat(answer).containsIgnoringCase("UNIFEBE");
        assertThat(answer).containsIgnoringCase("SENAI");
        assertThat(answer).doesNotContain("FORMAÇÃO ACADÊMICA");
        assertThat(answer).doesNotContain("Casal Bank");
        assertThat(answer).doesNotStartWith("É um currículo");
        assertThat(answer).doesNotContain("UNIVALI");
        assertThat(answer.length()).isLessThan(420);

        String project = ExcerptChat.compose("O que é o Casal Bank?", chunk);
        assertThat(project).containsIgnoringCase("Casal Bank");
        assertThat(project).doesNotContain("UNIFEBE");
        assertThat(project).doesNotContain("Operador de Tecnologia");
    }
}

