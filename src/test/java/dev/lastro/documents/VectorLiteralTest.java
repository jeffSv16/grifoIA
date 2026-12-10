package dev.lastro.documents;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VectorLiteralTest {

    @Test
    void formatsAPgvectorLiteralWithoutSpaces() {
        String literal = VectorLiteral.format(new float[]{1f, 0.5f, 0f});

        assertThat(literal).isEqualTo("[1.0,0.5,0.0]");
    }
}
