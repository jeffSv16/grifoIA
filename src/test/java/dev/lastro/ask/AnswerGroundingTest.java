package dev.lastro.ask;

import dev.lastro.documents.Chunk;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AnswerGroundingTest {

    @Test
    void acceptsWordsThatAppearInTheChunk() {
        List<Chunk> context = List.of(chunk("Bacharelado em Sistemas de Informacao — UNIFEBE (cursando)."));

        assertThat(AnswerGrounding.grounded("Bacharelado em Sistemas de Informacao — UNIFEBE (cursando).", context))
                .isTrue();
    }

    @Test
    void rejectsAnInventedUniversity() {
        List<Chunk> context = List.of(chunk("Bacharelado em Sistemas de Informacao — UNIFEBE (cursando)."));

        assertThat(AnswerGrounding.grounded("Bacharelado pela UNIVALI.", context)).isFalse();
        assertThat(AnswerGrounding.invented("Bacharelado pela UNIVALI.", context)).contains("univali");
    }

    @Test
    void flagsADumpAsTooLong() {
        assertThat(AnswerGrounding.tooLong("Jeferson ".repeat(80))).isTrue();
        assertThat(AnswerGrounding.tooLong("É um currículo de Jeferson Vasselai.")).isFalse();
    }

    private static Chunk chunk(String text) {
        return new Chunk("c1", "d1", "curriculo", text, 0);
    }
}
