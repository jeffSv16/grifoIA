package dev.lastro.ask;

import dev.lastro.ai.ChatPort;
import dev.lastro.ai.ChatReply;
import dev.lastro.ai.ExcerptChat;
import dev.lastro.ai.UnreadableModelOutput;
import dev.lastro.documents.Chunk;
import dev.lastro.documents.InMemoryLibrary;
import dev.lastro.documents.LexicalRanker;
import dev.lastro.documents.Library;
import dev.lastro.documents.TextChunker;
import dev.lastro.usage.MemoryUsageStore;
import dev.lastro.usage.UsageEntry;
import dev.lastro.usage.UsageLog;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AskServiceTest {

    @Test
    void answersWhatThePdfIsAboutEvenWhenTheWordsAreNotInTheFile() {
        Library library = library();
        library.add(
                "ideia-36-cardapio-realidade-aumentada",
                "pdf",
                "Cardapio com realidade aumentada para o cliente ver o prato na mesa antes de pedir."
        );

        AskOutcome outcome = service(library, new ExcerptChat()).ask("o pdf se trata?");

        assertThat(outcome.status()).isEqualTo(AskStatus.ANSWERED);
        assertThat(outcome.answer()).containsIgnoringCase("cardapio");
        assertThat(outcome.answer().length()).isLessThan(420);
    }

    @Test
    void answersWithACitationFromTheRetrievedChunk() {
        Library library = library();
        library.add("Contrato", "texto", "O prazo de pagamento do contrato é de trinta dias após a entrega.");
        AskService service = service(library, new ExcerptChat());

        AskOutcome outcome = service.ask("Qual é o prazo de pagamento do contrato?");

        assertThat(outcome.status()).isEqualTo(AskStatus.ANSWERED);
        assertThat(outcome.provider()).isEqualTo("local");
        assertThat(outcome.promptVersion()).isEqualTo(AskPrompt.VERSION);
        assertThat(outcome.citations()).hasSize(1);
        assertThat(outcome.citations().getFirst().excerpt()).contains("trinta dias");
        assertThat(outcome.answer()).containsIgnoringCase("trinta dias");
        assertThat(outcome.answer()).doesNotContain("No documento");
    }

    @Test
    void refusesWhenTheLibraryIsEmpty() {
        ChatPort chat = new ChatPort() {
            @Override
            public String name() {
                return "should-not-run";
            }

            @Override
            public ChatReply answer(String question, List<Chunk> context) {
                throw new AssertionError("o modelo não deveria ser chamado sem trecho");
            }
        };

        AskOutcome outcome = service(library(), chat).ask("qual a capital da frança");

        assertThat(outcome.status()).isEqualTo(AskStatus.NO_SOURCE);
        assertThat(outcome.message()).isEqualTo("Não tem documento na mesa pra responder.");
        assertThat(outcome.citations()).isNull();
    }

    @Test
    void notifiesWhenTheQuestionDoesNotFitThePdf() {
        Library library = library();
        library.add(
                "curriculo",
                "pdf",
                "Bacharelado em Sistemas de Informacao — UNIFEBE (cursando)."
        );

        AskOutcome outcome = service(library, new ExcerptChat()).ask("Qual é o prazo de pagamento do contrato?");

        assertThat(outcome.status()).isEqualTo(AskStatus.NO_SOURCE);
        assertThat(outcome.message()).isEqualTo("Essa pergunta não faz sentido com o PDF.");
    }

    @Test
    void answersWhatTheDocumentIsUsingFallbackChunks() {
        Library library = library();
        library.add("Contrato", "texto", "O prazo de pagamento do contrato é de trinta dias após a entrega.");
        AskService service = service(library, new ExcerptChat());

        AskOutcome outcome = service.ask("O pdf é o que?");

        assertThat(outcome.status()).isEqualTo(AskStatus.ANSWERED);
        assertThat(outcome.answer()).startsWith("É um contrato");
        assertThat(outcome.answer()).doesNotContain("É o documento");
        assertThat(outcome.citations()).isNotEmpty();
    }

    @Test
    void transcriptsTheNewestDocumentSeparately() {
        Library library = library();
        library.add("Antigo", "texto", "Texto velho.");
        library.add(
                "curriculo-jeferson",
                "pdf",
                "Jeferson Vasselai Desenvolvedor Full Stack. Experiencia em Java e C#."
        );
        AskService service = service(library, new ExcerptChat());

        AskOutcome outcome = service.transcript();

        assertThat(outcome.status()).isEqualTo(AskStatus.ANSWERED);
        assertThat(outcome.provider()).isEqualTo("transcript");
        assertThat(outcome.answer()).contains("Jeferson Vasselai");
        assertThat(outcome.answer()).contains("Experiencia em Java");
        assertThat(outcome.answer()).doesNotContain("Texto velho");
    }

    @Test
    void rejectsACitationTheModelInvented() {
        Library library = library();
        library.add("Contrato", "texto", "O prazo de pagamento do contrato é de trinta dias após a entrega.");
        ChatPort liar = new ChatPort() {
            @Override
            public String name() {
                return "liar";
            }

            @Override
            public ChatReply answer(String question, List<Chunk> context) {
                return new ChatReply(new DraftAnswer("São noventa dias.", List.of("chunk-inventado")), 12, 4);
            }
        };

        AskOutcome outcome = service(library, liar).ask("Qual é o prazo de pagamento?");

        assertThat(outcome.status()).isEqualTo(AskStatus.REJECTED);
        assertThat(outcome.reason()).isEqualTo("CITATION_NOT_IN_CONTEXT");
        assertThat(outcome.answer()).isNull();
    }

    @Test
    void rejectsAnInventedInstitutionEvenWithAValidCitation() {
        Library library = library();
        library.add(
                "curriculo",
                "pdf",
                "Bacharelado em Sistemas de Informação — UNIFEBE (cursando). Técnico em Desenvolvimento de Sistemas — SENAI."
        );
        ChatPort liar = new ChatPort() {
            @Override
            public String name() {
                return "liar";
            }

            @Override
            public ChatReply answer(String question, List<Chunk> context) {
                return new ChatReply(
                        new DraftAnswer("Bacharelado pela UNIVALI.", List.of(context.getFirst().id())),
                        12,
                        4
                );
            }
        };

        AskOutcome outcome = service(library, liar).ask("Ele é formado no que?");

        assertThat(outcome.status()).isEqualTo(AskStatus.REJECTED);
        assertThat(outcome.reason()).isEqualTo("UNGROUNDED");
    }

    @Test
    void rejectsADumpOfTheWholeDocument() {
        Library library = library();
        String blob = "Jeferson Vasselai. ".repeat(80);
        library.add("curriculo", "pdf", blob);
        ChatPort dumper = new ChatPort() {
            @Override
            public String name() {
                return "dumper";
            }

            @Override
            public ChatReply answer(String question, List<Chunk> context) {
                return new ChatReply(
                        new DraftAnswer(context.getFirst().text(), List.of(context.getFirst().id())),
                        12,
                        4
                );
            }
        };

        AskOutcome outcome = service(library, dumper).ask("Do que se trata?");

        assertThat(outcome.status()).isEqualTo(AskStatus.REJECTED);
        assertThat(outcome.reason()).isEqualTo("TOO_LONG");
    }

    @Test
    void rejectsUnreadableModelOutput() {
        Library library = library();
        library.add("Contrato", "texto", "O prazo de pagamento do contrato é de trinta dias após a entrega.");
        ChatPort broken = new ChatPort() {
            @Override
            public String name() {
                return "broken";
            }

            @Override
            public ChatReply answer(String question, List<Chunk> context) {
                throw new UnreadableModelOutput("JSON inválido");
            }
        };

        AskOutcome outcome = service(library, broken).ask("Qual é o prazo de pagamento?");

        assertThat(outcome.reason()).isEqualTo("UNREADABLE");
    }

    @Test
    void rejectsABlankQuestion() {
        AskService service = service(library(), new ExcerptChat());

        assertThatThrownBy(() -> service.ask("  "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void blocksWhenTheMonthlyTokenCeilingWasHit() {
        Library library = library();
        library.add("Contrato", "texto", "O prazo de pagamento do contrato é de trinta dias após a entrega.");
        MemoryUsageStore store = new MemoryUsageStore();
        store.add(new UsageEntry(Instant.now(), AskStatus.ANSWERED, "openai", AskPrompt.VERSION, 1, 80, 20));
        AskService service = new AskService(
                library,
                new ExcerptChat(),
                new UsageLog(store, 100),
                new MemoryAskHistoryStore(),
                4
        );

        AskOutcome outcome = service.ask("Qual é o prazo de pagamento?");

        assertThat(outcome.status()).isEqualTo(AskStatus.COST_CEILING);
        assertThat(outcome.reason()).isEqualTo("COST_CEILING");
    }

    @Test
    void keepsAskedQuestionsInHistory() {
        Library library = library();
        library.add("Contrato", "texto", "O prazo de pagamento do contrato é de trinta dias após a entrega.");
        MemoryAskHistoryStore history = new MemoryAskHistoryStore();
        AskService service = new AskService(
                library,
                new ExcerptChat(),
                new UsageLog(new MemoryUsageStore(), 0),
                history,
                4
        );

        service.ask("Qual é o prazo de pagamento do contrato?");

        assertThat(history.recent()).hasSize(1);
        assertThat(history.recent().getFirst().question()).isEqualTo("Qual é o prazo de pagamento do contrato?");
        assertThat(history.recent().getFirst().status()).isEqualTo(AskStatus.ANSWERED);
    }

    private static AskService service(Library library, ChatPort chat) {
        return new AskService(library, chat, new UsageLog(new MemoryUsageStore(), 0), new MemoryAskHistoryStore(), 4);
    }

    private static Library library() {
        return new InMemoryLibrary(new TextChunker(800, 120), new LexicalRanker());
    }
}
