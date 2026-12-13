package dev.lastro.ask;

import dev.lastro.ai.ChatPort;
import dev.lastro.ai.ChatReply;
import dev.lastro.ai.ExcerptChat;
import dev.lastro.ai.UnreadableModelOutput;
import dev.lastro.documents.Chunk;
import dev.lastro.documents.Library;
import dev.lastro.documents.TextSnippet;
import dev.lastro.usage.UsageEntry;
import dev.lastro.usage.UsageLog;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import dev.lastro.documents.StoredDocument;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AskService {

    private final Library library;
    private final ChatPort chat;
    private final UsageLog usageLog;
    private final AskHistoryStore history;
    private final int limit;

    public AskService(
            Library library,
            ChatPort chat,
            UsageLog usageLog,
            AskHistoryStore history,
            @Value("${lastro.retrieval.limit:4}") int limit
    ) {
        this.library = library;
        this.chat = chat;
        this.usageLog = usageLog;
        this.history = history;
        this.limit = limit;
    }

    public AskOutcome ask(String question) {
        String cleaned = question == null ? "" : question.trim();
        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException("A pergunta está vazia.");
        }

        if (usageLog.overCeiling()) {
            AskOutcome blocked = AskOutcome.costCeiling(usageLog.usedTokensThisMonth(), usageLog.tokenCeiling());
            record(cleaned, blocked, 0, null, null);
            return blocked;
        }

        int retrieve = Math.min(Math.max(limit, 4), 8);
        List<Chunk> context = library.search(cleaned, retrieve);
        if (context.isEmpty() && ExcerptChat.overviewQuestion(cleaned)) {
            context = library.recentChunks(4);
        }
        if (context.isEmpty()) {
            boolean hasDocument = !library.list().isEmpty();
            AskOutcome empty = AskOutcome.noSource(hasDocument);
            record(cleaned, empty, 0, null, null);
            return empty;
        }

        ChatReply reply;
        try {
            reply = chat.answer(cleaned, context);
        } catch (UnreadableModelOutput exception) {
            AskOutcome rejected = AskOutcome.rejected("UNREADABLE", chat.name());
            record(cleaned, rejected, 0, null, null);
            return rejected;
        }

        Set<String> allowed = context.stream().map(Chunk::id).collect(Collectors.toSet());
        CitationGuard.Verdict verdict = CitationGuard.check(reply.draft(), allowed);
        if (!verdict.accepted()) {
            AskOutcome rejected = AskOutcome.rejected(verdict.reason(), chat.name());
            record(cleaned, rejected, 0, reply.promptTokens(), reply.completionTokens());
            return rejected;
        }

        String answer = reply.draft().answer().trim();
        if (AnswerGrounding.tooLong(answer)) {
            AskOutcome dumped = AskOutcome.rejected("TOO_LONG", chat.name());
            record(cleaned, dumped, 0, reply.promptTokens(), reply.completionTokens());
            return dumped;
        }
        if (!AnswerGrounding.grounded(answer, context)) {
            AskOutcome invented = AskOutcome.rejected("UNGROUNDED", chat.name());
            record(cleaned, invented, 0, reply.promptTokens(), reply.completionTokens());
            return invented;
        }
        List<CitationView> citations = views(reply.draft(), context, answer);
        AskOutcome answered = AskOutcome.answered(answer, citations, chat.name());
        record(cleaned, answered, citations.size(), reply.promptTokens(), reply.completionTokens());
        return answered;
    }

    /** Devolve o texto completo do documento mais recente, separado da pergunta normal. */
    public AskOutcome transcript() {
        if (usageLog.overCeiling()) {
            AskOutcome blocked = AskOutcome.costCeiling(usageLog.usedTokensThisMonth(), usageLog.tokenCeiling());
            record("Transcrever tudo", blocked, 0, null, null);
            return blocked;
        }

        StoredDocument newest = library.list().stream()
                .max(Comparator.comparing(StoredDocument::createdAt))
                .orElse(null);
        if (newest == null) {
            AskOutcome empty = AskOutcome.noSource();
            record("Transcrever tudo", empty, 0, null, null);
            return empty;
        }

        List<Chunk> chunks = library.chunksOf(newest.id());
        if (chunks.isEmpty()) {
            AskOutcome empty = AskOutcome.noSource();
            record("Transcrever tudo", empty, 0, null, null);
            return empty;
        }

        String text = chunks.stream()
                .sorted(Comparator.comparingInt(Chunk::position))
                .map(Chunk::text)
                .collect(Collectors.joining("\n\n"))
                .trim();
        List<CitationView> citations = List.of(new CitationView(
                chunks.getFirst().id(),
                newest.id(),
                newest.title(),
                TextSnippet.excerpt(text, 280)
        ));
        AskOutcome answered = AskOutcome.answered(text, citations, "transcript");
        record("Transcrever tudo", answered, citations.size(), null, null);
        return answered;
    }

    private List<CitationView> views(DraftAnswer draft, List<Chunk> context, String answer) {
        Map<String, Chunk> byId = context.stream().collect(Collectors.toMap(Chunk::id, Function.identity()));
        Set<String> seen = new LinkedHashSet<>(draft.citations());
        List<CitationView> views = new ArrayList<>();
        for (String id : seen) {
            Chunk chunk = byId.get(id);
            views.add(new CitationView(
                    chunk.id(),
                    chunk.documentId(),
                    chunk.documentTitle(),
                    TextSnippet.around(chunk.text(), answer, 280)
            ));
        }
        return List.copyOf(views);
    }

    private void record(
            String question,
            AskOutcome outcome,
            int citationCount,
            Integer promptTokens,
            Integer completionTokens
    ) {
        Instant at = Instant.now();
        usageLog.add(new UsageEntry(
                at,
                outcome.status(),
                outcome.provider(),
                AskPrompt.VERSION,
                citationCount,
                promptTokens,
                completionTokens
        ));
        history.add(new AskHistoryEntry(
                at,
                question,
                outcome.status(),
                outcome.answer(),
                outcome.provider(),
                outcome.reason(),
                outcome.message()
        ));
    }
}
