package dev.lastro.ask;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CitationGuardTest {

    @Test
    void acceptsCitationThatWasRetrieved() {
        DraftAnswer draft = new DraftAnswer("O prazo é de trinta dias.", List.of("chunk-1"));

        CitationGuard.Verdict verdict = CitationGuard.check(draft, Set.of("chunk-1", "chunk-2"));

        assertThat(verdict.accepted()).isTrue();
    }

    @Test
    void rejectsCitationOutsideTheContext() {
        DraftAnswer draft = new DraftAnswer("Inventei uma cláusula.", List.of("chunk-fantasma"));

        CitationGuard.Verdict verdict = CitationGuard.check(draft, Set.of("chunk-1"));

        assertThat(verdict.accepted()).isFalse();
        assertThat(verdict.reason()).isEqualTo("CITATION_NOT_IN_CONTEXT");
    }

    @Test
    void rejectsAnswerWithoutCitation() {
        DraftAnswer draft = new DraftAnswer("Tem resposta, mas não tem fonte.", List.of());

        CitationGuard.Verdict verdict = CitationGuard.check(draft, Set.of("chunk-1"));

        assertThat(verdict.reason()).isEqualTo("MISSING_CITATION");
    }

    @Test
    void rejectsEmptyAnswer() {
        DraftAnswer draft = new DraftAnswer("  ", List.of("chunk-1"));

        CitationGuard.Verdict verdict = CitationGuard.check(draft, Set.of("chunk-1"));

        assertThat(verdict.reason()).isEqualTo("EMPTY_ANSWER");
    }
}
