package dev.lastro.ai;

import dev.lastro.ask.AnswerGrounding;
import dev.lastro.ask.DraftAnswer;
import dev.lastro.documents.Chunk;
import dev.lastro.documents.LexicalRanker;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class ExcerptChat implements ChatPort {

    private static final Pattern SENTENCE = Pattern.compile("(?<=[.!?…])\\s+|\\n+");
    private static final Pattern SECTION_HEADER = Pattern.compile(
            "(?i)^\\s*\\d{1,2}\\s+[A-ZÀ-Ü0-9][A-ZÀ-Ü0-9\\s/—–-]{3,}$"
    );
    private static final Pattern EDUCATION_FACT = Pattern.compile(
            "(?i)((?:bacharelado|licenciatura|tecnico em|técnico em|tecnologo em|tecnólogo em|operador de tecnologia)[^.;\\n]{4,140})"
    );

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

        if (educationQuestion(question)) {
            ScoredMatch education = educationAnswer(context);
            if (education != null && !education.answer().isBlank()) {
                return new ChatReply(new DraftAnswer(education.answer(), List.of(education.chunkId())), null, null);
            }
        }

        ScoredMatch match = bestAcross(question, context);
        if (match == null || match.answer().isBlank()) {
            match = fallbackSentence(context.getFirst());
        }
        if (match == null || match.answer().isBlank()) {
            return new ChatReply(new DraftAnswer("", List.of()), null, null);
        }
        return new ChatReply(new DraftAnswer(match.answer(), List.of(match.chunkId())), null, null);
    }

    static String compose(String question, Chunk chunk) {
        if (overviewQuestion(question)) {
            return DocumentOverview.describe(chunk);
        }
        if (educationQuestion(question)) {
            ScoredMatch education = educationAnswer(List.of(chunk));
            if (education != null && !education.answer().isBlank()) {
                return education.answer();
            }
        }
        return bestSentence(question, chunk.text());
    }

    public static boolean educationQuestion(String question) {
        String q = fold(question);
        return q.contains("formado")
                || q.contains("formacao")
                || q.contains("gradu")
                || q.contains("faculdade")
                || q.contains("universidade")
                || q.contains("estudou")
                || q.contains("curso superior")
                || q.contains("escolaridade");
    }

    private static ScoredMatch educationAnswer(List<Chunk> context) {
        List<String> facts = new ArrayList<>();
        String chunkId = null;
        for (Chunk chunk : context) {
            java.util.regex.Matcher matcher = EDUCATION_FACT.matcher(chunk.text() == null ? "" : chunk.text());
            while (matcher.find()) {
                String fact = clean(matcher.group(1)).replaceAll("\\.$", "");
                if (fact.length() < 18 || isSectionHeader(fact)) {
                    continue;
                }
                facts.add(fact);
                if (chunkId == null) {
                    chunkId = chunk.id();
                }
            }
        }
        if (facts.isEmpty() || chunkId == null) {
            return null;
        }
        List<String> unique = facts.stream().distinct().limit(3).toList();
        String answer = String.join("; ", unique) + ".";
        if (answer.length() > AnswerGrounding.MAX_ASK_CHARS) {
            answer = unique.getFirst() + ".";
        }
        return new ScoredMatch(chunkId, answer, unique.size() + 10);
    }

    private static ScoredMatch bestAcross(String question, List<Chunk> context) {
        Set<String> query = expandQuery(question);
        ScoredMatch best = null;
        for (Chunk chunk : context) {
            Scored local = bestScoredSentence(question, chunk.text(), query);
            if (local == null || local.sentence().isBlank() || local.score() <= 0) {
                continue;
            }
            if (best == null || local.score() > best.score()) {
                best = new ScoredMatch(chunk.id(), clean(local.sentence()), local.score());
            }
        }
        return best;
    }

    private static ScoredMatch fallbackSentence(Chunk chunk) {
        for (String sentence : sentences(chunk.text())) {
            String line = clean(sentence);
            if (line.length() >= 20 && line.length() <= 180 && !isSectionHeader(line)) {
                return new ScoredMatch(chunk.id(), line, 1);
            }
        }
        return null;
    }

    static String bestSentence(String question, String text) {
        Set<String> query = expandQuery(question);
        Scored best = bestScoredSentence(question, text, query);
        if (best == null || best.score() <= 0) {
            return "";
        }
        return clean(best.sentence());
    }

    private static Scored bestScoredSentence(String question, String text, Set<String> query) {
        List<String> sentences = sentences(text);
        if (sentences.isEmpty() || query.isEmpty()) {
            return null;
        }
        return sentences.stream()
                .map(sentence -> new Scored(sentence, scoreSentence(query, sentence)))
                .max(Comparator.comparingInt(Scored::score)
                        .thenComparingInt(scored -> -scored.sentence().length()))
                .orElse(null);
    }

    private static int scoreSentence(Set<String> query, String sentence) {
        String line = sentence.replaceAll("\\s+", " ").trim();
        if (line.isBlank() || isSectionHeader(line) || line.length() > 280) {
            return -100;
        }
        int score = overlap(query, LexicalRanker.tokens(line));
        if (line.length() < 25) {
            score -= 3;
        }
        if (line.length() < 40 && fold(line).contains("formacao") && !EDUCATION_FACT.matcher(line).find()) {
            score -= 8;
        }
        return score;
    }

    static boolean isSectionHeader(String line) {
        String compact = line.replaceAll("\\s+", " ").trim();
        if (SECTION_HEADER.matcher(compact).matches()) {
            return true;
        }
        String folded = fold(compact);
        return folded.matches("\\d{1,2}\\s+formacao academica")
                || folded.equals("formacao academica")
                || folded.matches("\\d{1,2}\\s+experiencia profissional.*")
                || folded.matches("\\d{1,2}\\s+competencias tecnicas")
                || folded.matches("\\d{1,2}\\s+resumo profissional")
                || folded.matches("\\d{1,2}\\s+projetos em destaque")
                || folded.matches("\\d{1,2}\\s+qualificacoes adicionais");
    }

    static Set<String> expandQuery(String question) {
        Set<String> query = new HashSet<>(LexicalRanker.tokens(question));
        String q = fold(question);
        if (educationQuestion(question)) {
            query.addAll(List.of(
                    "formacao", "formação", "formado", "bacharel", "bacharelado",
                    "tecnologo", "tecnólogo", "tecnico", "técnico",
                    "graduacao", "graduação", "curso", "faculdade", "universidade",
                    "licenciatura", "ensino", "cursando"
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

    public static boolean overviewQuestion(String question) {
        if (question == null || question.isBlank()) {
            return false;
        }
        String q = question.toLowerCase(Locale.ROOT)
                .replace('?', ' ')
                .replace('!', ' ')
                .replaceAll("\\s+", " ")
                .trim();

        return q.contains("do que se trata")
                || q.contains("de que se trata")
                || q.contains("se trata")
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
