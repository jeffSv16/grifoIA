package dev.lastro.ai;

import dev.lastro.ask.DraftAnswer;
import dev.lastro.documents.Chunk;
import dev.lastro.documents.LexicalRanker;
import dev.lastro.documents.TextSnippet;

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
        String answer = compose(question, chunk);
        if (answer.isBlank()) {
            return new ChatReply(new DraftAnswer("", List.of()), null, null);
        }
        return new ChatReply(new DraftAnswer(answer, List.of(chunk.id())), null, null);
    }

    static String compose(String question, Chunk chunk) {
        if (overviewQuestion(question)) {
            String opening = firstSentence(chunk.text());
            if (opening.isBlank()) {
                return "É o documento \"" + chunk.documentTitle() + "\".";
            }
            return "É o documento \"" + chunk.documentTitle() + "\": " + opening;
        }
        return bestSentence(question, chunk.text());
    }

    static String bestSentence(String question, String text) {
        Set<String> query = LexicalRanker.tokens(question);
        List<String> sentences = sentences(text);
        if (sentences.isEmpty()) {
            return "";
        }
        if (query.isEmpty()) {
            return "";
        }
        Scored best = sentences.stream()
                .map(sentence -> new Scored(sentence, overlap(query, LexicalRanker.tokens(sentence))))
                .max(Comparator.comparingInt(Scored::score))
                .orElse(new Scored(sentences.getFirst(), 0));
        if (best.score() <= 0) {
            // O trecho já veio da busca; sem sobreposição léxica, devolve a abertura.
            return clean(sentences.getFirst());
        }
        return clean(best.sentence());
    }

    static boolean overviewQuestion(String question) {
        if (question == null || question.isBlank()) {
            return false;
        }
        String q = question.toLowerCase(Locale.ROOT);
        return q.contains("o que")
                || q.contains("sobre o que")
                || q.contains("assunto")
                || q.contains("resumo")
                || q.contains("resume")
                || q.contains("trata")
                || q.contains("documento")
                || q.contains("arquivo")
                || q.contains("pdf");
    }

    private static String firstSentence(String text) {
        List<String> sentences = sentences(text);
        if (sentences.isEmpty()) {
            return TextSnippet.excerpt(text == null ? "" : text, 160);
        }
        return clean(sentences.getFirst());
    }

    private static List<String> sentences(String text) {
        return Arrays.stream(SENTENCE.split(text == null ? "" : text))
                .map(String::trim)
                .filter(sentence -> !sentence.isBlank())
                .toList();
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

    private record Scored(String sentence, int score) {
    }
}
