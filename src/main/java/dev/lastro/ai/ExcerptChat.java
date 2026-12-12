package dev.lastro.ai;

import dev.lastro.ask.DraftAnswer;
import dev.lastro.documents.Chunk;
import dev.lastro.documents.LexicalRanker;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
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
        if (context.isEmpty()) {
            return new ChatReply(new DraftAnswer("", List.of()), null, null);
        }
        if (overviewQuestion(question)) {
            Chunk chunk = context.getFirst();
            String overview = DocumentOverview.describe(chunk);
            return new ChatReply(new DraftAnswer(overview, List.of(chunk.id())), null, null);
        }

        ScoredMatch match = bestAcross(question, context);
        if (match == null || match.answer().isBlank()) {
            return new ChatReply(new DraftAnswer("", List.of()), null, null);
        }
        return new ChatReply(new DraftAnswer(match.answer(), List.of(match.chunkId())), null, null);
    }

    static String compose(String question, Chunk chunk) {
        if (overviewQuestion(question)) {
            return DocumentOverview.describe(chunk);
        }
        return bestSentence(question, chunk.text());
    }

    private static ScoredMatch bestAcross(String question, List<Chunk> context) {
        Set<String> query = expandQuery(question);
        ScoredMatch best = null;
        for (Chunk chunk : context) {
            String sentence = bestSentence(question, chunk.text());
            if (sentence.isBlank()) {
                continue;
            }
            int score = overlap(query, LexicalRanker.tokens(sentence));
            if (best == null || score > best.score()) {
                best = new ScoredMatch(chunk.id(), sentence, score);
            }
        }
        if (best != null && best.score() > 0) {
            return best;
        }
        // sem match léxico: usa o melhor trecho mesmo assim, se houver frase
        return best;
    }

    static String bestSentence(String question, String text) {
        Set<String> query = expandQuery(question);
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

    static Set<String> expandQuery(String question) {
        Set<String> query = new HashSet<>(LexicalRanker.tokens(question));
        String q = fold(question);
        if (q.contains("formado") || q.contains("formacao") || q.contains("gradu")
                || q.contains("curso") || q.contains("faculdade") || q.contains("universidade")
                || q.contains("estudou") || q.contains("estudo")) {
            query.addAll(List.of(
                    "formacao", "formação", "formado", "bacharel", "bacharelado",
                    "tecnologo", "tecnólogo", "graduacao", "graduação", "curso",
                    "faculdade", "universidade", "licenciatura", "ensino"
            ));
        }
        if (q.contains("experiencia") || q.contains("trabalhou") || q.contains("emprego")
                || q.contains("empresa")) {
            query.addAll(List.of("experiencia", "experiência", "trabalho", "empresa", "atuacao", "atuação"));
        }
        if (q.contains("telefone") || q.contains("contato") || q.contains("email") || q.contains("e-mail")) {
            query.addAll(List.of("telefone", "email", "contato", "celular", "linkedin"));
        }
        return query;
    }

    private static String fold(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT)
                .replace('á', 'a').replace('à', 'a').replace('ã', 'a').replace('â', 'a')
                .replace('é', 'e').replace('ê', 'e')
                .replace('í', 'i')
                .replace('ó', 'o').replace('ô', 'o').replace('õ', 'o')
                .replace('ú', 'u').replace('ç', 'c');
    }

    static boolean overviewQuestion(String question) {
        if (question == null || question.isBlank()) {
            return false;
        }
        String q = question.toLowerCase(Locale.ROOT)
                .replace('?', ' ')
                .replace('!', ' ')
                .replaceAll("\\s+", " ")
                .trim();

        // Só visão geral do documento — NÃO qualquer pergunta com "o que"
        // (ex.: "formado no que?" não é overview).
        return q.contains("do que se trata")
                || q.contains("de que se trata")
                || q.contains("sobre o que")
                || q.contains("qual o assunto")
                || q.contains("qual assunto")
                || q.contains("resumo do")
                || q.contains("resume o")
                || q.contains("resume esse")
                || q.contains("resume este")
                || q.matches(".*\\bo que (é|e) (o |esse |este )?(pdf|documento|arquivo)\\b.*")
                || q.matches(".*\\b(pdf|documento|arquivo) (é|e) o que\\b.*")
                || q.equals("o que é")
                || q.equals("o que e")
                || q.equals("o pdf é o que")
                || q.equals("o pdf e o que")
                || q.equals("o documento é o que")
                || q.equals("o documento e o que")
                || q.equals("o arquivo é o que")
                || q.equals("o arquivo e o que");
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

    private record ScoredMatch(String chunkId, String answer, int score) {
    }
}
