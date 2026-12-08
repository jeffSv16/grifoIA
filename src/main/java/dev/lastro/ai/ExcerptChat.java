package dev.lastro.ai;

import dev.lastro.ask.DraftAnswer;
import dev.lastro.documents.Chunk;
import dev.lastro.documents.TextSnippet;

import java.util.List;

public final class ExcerptChat implements ChatPort {

    @Override
    public String name() {
        return "local";
    }

    @Override
    public ChatReply answer(String question, List<Chunk> context) {
        Chunk chunk = context.getFirst();
        String excerpt = TextSnippet.excerpt(chunk.text(), 280);
        String answer = "No documento \"" + chunk.documentTitle() + "\": " + excerpt;
        return new ChatReply(new DraftAnswer(answer, List.of(chunk.id())), null, null);
    }
}
