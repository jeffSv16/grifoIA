package dev.lastro.documents;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class LexicalRanker {

    private static final Pattern TOKEN = Pattern.compile("\\p{L}{3,}");
    private static final Set<String> STOPWORDS = Set.of(
            "que", "para", "com", "uma", "por", "dos", "das", "nao", "não",
            "uns", "nas", "nos", "como", "mais", "seu", "sua"
    );

    public List<Chunk> rank(String question, List<Chunk> chunks, int limit) {
        Set<String> query = expand(tokens(question), question);
        if (query.isEmpty() || limit < 1) {
            return List.of();
        }
        return chunks.stream()
                .map(chunk -> new Scored(chunk, score(query, tokens(chunk.text()))))
                .filter(scored -> scored.score > 0)
                .sorted(Comparator.comparingInt(Scored::score).reversed()
                        .thenComparing(scored -> scored.chunk.documentId())
                        .thenComparingInt(scored -> scored.chunk.position()))
                .limit(limit)
                .map(Scored::chunk)
                .toList();
    }

    private static int score(Set<String> query, Set<String> text) {
        int shared = 0;
        for (String token : query) {
            if (text.contains(token)) {
                shared++;
            }
        }
        return shared;
    }

    public static Set<String> tokens(String text) {
        Set<String> found = new HashSet<>();
        var matcher = TOKEN.matcher(text.toLowerCase(Locale.ROOT));
        while (matcher.find()) {
            String token = matcher.group();
            if (!STOPWORDS.contains(token)) {
                found.add(token);
            }
        }
        return found;
    }

    private static Set<String> expand(Set<String> query, String question) {
        Set<String> expanded = new HashSet<>(query);
        String q = question.toLowerCase(Locale.ROOT)
                .replace('á', 'a').replace('à', 'a').replace('ã', 'a').replace('â', 'a')
                .replace('é', 'e').replace('ê', 'e')
                .replace('í', 'i')
                .replace('ó', 'o').replace('ô', 'o').replace('õ', 'o')
                .replace('ú', 'u').replace('ç', 'c');
        if (q.contains("formado") || q.contains("formacao") || q.contains("gradu")
                || q.contains("curso") || q.contains("faculdade") || q.contains("universidade")) {
            expanded.addAll(Set.of(
                    "formacao", "formação", "formado", "bacharel", "bacharelado",
                    "tecnologo", "tecnólogo", "tecnico", "técnico",
                    "graduacao", "graduação", "curso",
                    "faculdade", "universidade", "licenciatura", "ensino", "cursando"
            ));
        }
        return expanded;
    }

    private record Scored(Chunk chunk, int score) {
    }
}
