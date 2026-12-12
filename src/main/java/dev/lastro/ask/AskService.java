package dev.lastro.ask;

import dev.lastro.ai.ChatPort;
import dev.lastro.ai.ChatReply;
import dev.lastro.ai.UnreadableModelOutput;
import dev.lastro.documents.Chunk;
import dev.lastro.documents.Library;
import dev.lastro.documents.TextSnippet;
import dev.lastro.usage.UsageEntry;
import dev.lastro.usage.UsageLog;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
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
    private final int limit;

    public AskService(Library library, ChatPort chat, UsageLog usageLog, @Value("${lastro.retrieval.limit:4}") int limit) {
        this.library = library;
        this.chat = chat;
        this.usageLog = usageLog;
        this.limit = limit;
    }

    public AskOutcome ask(String question) {
        String cleaned = question == null ? "" : question.trim();
        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException("A pergunta está vazia.");
        }

        if (usageLog.overCeiling()) {
            AskOutcome blocked = AskOutcome.costCeiling(usageLog.usedTokensThisMonth(), usageLog.tokenCeiling());
            record(AskStatus.COST_CEILING, null, 0, null, null);
            return blocked;
        }

        List<Chunk> context = library.search(cleaned, limit);
        if (context.isEmpty()) {
            context = library.recentChunks(limit);
        }
        if (context.isEmpty()) {
            record(AskStatus.NO_SOURCE, null, 0, null, null);
            return AskOutcome.noSource();
        }

        ChatReply reply;
        try {
            reply = chat.answer(cleaned, context);
        } catch (UnreadableModelOutput exception) {
            record(AskStatus.REJECTED, chat.name(), 0, null, null);
            return AskOutcome.rejected("UNREADABLE", chat.name());
        }

        Set<String> allowed = context.stream().map(Chunk::id).collect(Collectors.toSet());
        CitationGuard.Verdict verdict = CitationGuard.check(reply.draft(), allowed);
        if (!verdict.accepted()) {
            record(AskStatus.REJECTED, chat.name(), 0, reply.promptTokens(), reply.completionTokens());
            return AskOutcome.rejected(verdict.reason(), chat.name());
        }

        List<CitationView> citations = views(reply.draft(), context);
        record(AskStatus.ANSWERED, chat.name(), citations.size(), reply.promptTokens(), reply.completionTokens());
        return AskOutcome.answered(reply.draft().answer().trim(), citations, chat.name());
    }

    private List<CitationView> views(DraftAnswer draft, List<Chunk> context) {
        Map<String, Chunk> byId = context.stream().collect(Collectors.toMap(Chunk::id, Function.identity()));
        Set<String> seen = new LinkedHashSet<>(draft.citations());
        List<CitationView> views = new ArrayList<>();
        for (String id : seen) {
            Chunk chunk = byId.get(id);
            views.add(new CitationView(
                    chunk.id(),
                    chunk.documentId(),
                    chunk.documentTitle(),
                    TextSnippet.excerpt(chunk.text(), 280)
            ));
        }
        return List.copyOf(views);
    }

    private void record(AskStatus status, String provider, int citationCount, Integer promptTokens, Integer completionTokens) {
        usageLog.add(new UsageEntry(
                Instant.now(),
                status,
                provider,
                AskPrompt.VERSION,
                citationCount,
                promptTokens,
                completionTokens
        ));
    }
}
