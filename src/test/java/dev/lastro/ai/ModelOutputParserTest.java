package dev.lastro.ai;

import dev.lastro.ask.DraftAnswer;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ModelOutputParserTest {

    private final ModelOutputParser parser = new ModelOutputParser(JsonMapper.builder().build());

    @Test
    void readsPlainJson() {
        DraftAnswer draft = parser.parse("{\"answer\":\"trinta dias\",\"citations\":[\"c1\"]}");

        assertThat(draft.answer()).isEqualTo("trinta dias");
        assertThat(draft.citations()).containsExactly("c1");
    }

    @Test
    void readsJsonInsideAFence() {
        DraftAnswer draft = parser.parse("""
                ```json
                {"answer":"ok","citations":["c9"]}
                ```
                """);

        assertThat(draft.citations()).containsExactly("c9");
    }

    @Test
    void rejectsTextThatIsNotJson() {
        assertThatThrownBy(() -> parser.parse("claro, o prazo é trinta dias"))
                .isInstanceOf(UnreadableModelOutput.class);
    }
}
