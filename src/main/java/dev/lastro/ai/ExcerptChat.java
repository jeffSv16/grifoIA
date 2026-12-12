package dev.lastro.ai;

import dev.lastro.ask.DraftAnswer;
import dev.lastro.documents.Chunk;
import dev.lastro.documents.LexicalRanker;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class ExcerptChat implements ChatPort {

    private static final Pattern SENTENCE = Pattern.compile("(?<=[.!?…])\\s+|\\n+");

    @Override
    public String name() {
        return "local";
    }

    @Override
    public ChatReply answer(String question, List<Chunk> context) {
        Chunk chunk = context.getFirst();
        String answer = bestSentence(question, chunk.text());
        return new ChatReply(new DraftAnswer(answer, List.of(chunk.id())), null, null);
    }

    static String bestSentence(String question, String text) {
        Set<String> query = LexicalRanker.tokens(question);
        List<String> sentences = Arrays.stream(SENTENCE.split(text == null ? "" : text))
                .map(String::trim)
                .filter(sentence -> !sentence.isBlank())
                .toList();
        if (sentences.isEmpty()) {
            return "";
        }
        if (query.isEmpty()) {
            return clean(sentences.getFirst());
        }
        return sentences.stream()
                .max(Comparator.comparingInt(sentence -> overlap(query, LexicalRanker.tokens(sentence))))
                .map(ExcerptChat::clean)
                .orElse(clean(sentences.getFirst()));
    }

    private static int overlap(Set<String> query, Set<String> sentence) {
        int shared = 0;
        for (String token : query) {
            if (sentence.contains(token)) {
                shared++;
            }
        }
        return shared;
    }

    private static String clean(String sentence) {
        String normalized = sentence.replaceAll("\\s+", " ").trim();
        if (normalized.isEmpty()) {
            return normalized;
        }
        char last = normalized.charAt(normalized.length() - 1);
        if (last != '.' && last != '!' && last != '?') {
            normalized = normalized + ".";
        }
        if (Character.isLowerCase(normalized.charAt(0))) {
            normalized = normalized.substring(0, 1).toUpperCase(Locale.ROOT) + normalized.substring(1);
        }
        return normalized;
    }
}
