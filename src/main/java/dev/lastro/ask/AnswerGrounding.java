package dev.lastro.ask;

import dev.lastro.documents.Chunk;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A resposta de pergunta precisa caber no texto dos trechos.
 * Palavra inventada (ex.: UNIVALI quando o PDF diz UNIFEBE) é recusada.
 */
public final class AnswerGrounding {

    public static final int MAX_ASK_CHARS = 420;

    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]{4,}");
    private static final Set<String> GLUE = Set.of(
            "curriculo", "currículo", "documento", "contrato", "aditivo",
            "arquivo", "sobre", "deste", "desta", "desse", "dessa",
            "trata", "resumo", "resposta"
    );

    private AnswerGrounding() {
    }

    public static boolean tooLong(String answer) {
        return answer != null && answer.trim().length() > MAX_ASK_CHARS;
    }

    public static boolean grounded(String answer, List<Chunk> context) {
        if (answer == null || answer.isBlank() || context == null || context.isEmpty()) {
            return false;
        }
        Set<String> source = tokens(join(context));
        if (source.isEmpty()) {
            return false;
        }
        Set<String> claimed = tokens(answer);
        claimed.removeAll(GLUE);
        for (String word : claimed) {
            if (!source.contains(word)) {
                return false;
            }
        }
        return true;
    }

    public static Set<String> invented(String answer, List<Chunk> context) {
        Set<String> source = tokens(join(context));
        Set<String> claimed = tokens(answer);
        claimed.removeAll(GLUE);
        Set<String> extra = new HashSet<>();
        for (String word : claimed) {
            if (!source.contains(word)) {
                extra.add(word);
            }
        }
        return extra;
    }

    private static String join(List<Chunk> context) {
        StringBuilder builder = new StringBuilder();
        for (Chunk chunk : context) {
            if (chunk.documentTitle() != null) {
                builder.append(' ').append(chunk.documentTitle());
            }
            if (chunk.text() != null) {
                builder.append(' ').append(chunk.text());
            }
        }
        return builder.toString();
    }

    static Set<String> tokens(String text) {
        Set<String> found = new HashSet<>();
        Matcher matcher = WORD.matcher(fold(text));
        while (matcher.find()) {
            found.add(matcher.group());
        }
        return found;
    }

    private static String fold(String value) {
        if (value == null) {
            return "";
        }
        String lower = value.toLowerCase(Locale.ROOT);
        return lower
                .replace('á', 'a').replace('à', 'a').replace('ã', 'a').replace('â', 'a')
                .replace('é', 'e').replace('ê', 'e')
                .replace('í', 'i')
                .replace('ó', 'o').replace('ô', 'o').replace('õ', 'o')
                .replace('ú', 'u').replace('ç', 'c');
    }
}
