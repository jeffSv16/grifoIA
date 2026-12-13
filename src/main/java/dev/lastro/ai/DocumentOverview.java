package dev.lastro.ai;

import dev.lastro.documents.Chunk;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Monta uma frase curta sobre o que o documento é, sem colar o nome do arquivo.
 */
public final class DocumentOverview {

    private static final Pattern PIPE = Pattern.compile("\\s*[|•]\\s*");
    private static final Pattern EMAIL = Pattern.compile("\\S+@\\S+");
    private static final Pattern PHONE = Pattern.compile("\\(?\\d{2}\\)?\\s*\\d{4,5}[-\\s]?\\d{4}");
    private static final Pattern URL = Pattern.compile("https?://\\S+|www\\.\\S+|linkedin\\.com/\\S+|github\\.com/\\S+", Pattern.CASE_INSENSITIVE);

    private DocumentOverview() {
    }

    public static String describe(Chunk chunk) {
        String title = chunk.documentTitle() == null ? "" : chunk.documentTitle();
        String text = chunk.text() == null ? "" : chunk.text().replaceAll("\\s+", " ").trim();
        String kind = kindOf(title, text);

        if ("currículo".equals(kind)) {
            String person = curriculumLead(text);
            if (!person.isBlank()) {
                return "É um currículo de " + person + ".";
            }
            return "É um currículo.";
        }

        String lead = shortLead(text);
        if (!lead.isBlank()) {
            return "É um " + kind + " sobre " + decapitalize(lead) + ".";
        }
        return "É um " + kind + ".";
    }

    static String kindOf(String title, String text) {
        String hay = (title + " " + text).toLowerCase(Locale.ROOT);
        if (hay.contains("curriculo") || hay.contains("currículo") || hay.contains("resumo profissional")
                || hay.contains("experiência profissional") || hay.contains("experiencia profissional")
                || hay.contains("desenvolvedor") || hay.contains("linkedin")) {
            return "currículo";
        }
        if (hay.contains("aditivo")) {
            return "aditivo";
        }
        if (hay.contains("contrato") || hay.contains("clausula") || hay.contains("cláusula")) {
            return "contrato";
        }
        if (hay.contains("nota fiscal") || hay.contains("nf-e")) {
            return "nota fiscal";
        }
        return "documento";
    }

    static String curriculumLead(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String cleaned = stripContacts(text);
        String[] parts = PIPE.split(cleaned, 3);
        String head = parts[0].trim();
        if (head.isBlank()) {
            return "";
        }

        // "Jeferson Vasselai Desenvolvedor Full Stack"
        String headLine = head.split("[.!?;\\n]", 2)[0].trim();
        headLine = headLine.replaceFirst("(?i)\\s+\\d{1,2}\\s+[A-ZÁ-Ú].*", "").trim();
        Matcher role = Pattern.compile(
                "(?i)^(?<name>.+?)\\s+(?<role>(?:Desenvolvedor|Engenheiro|Analista|Designer)(?:\\s+Full\\s+Stack)?(?:\\s*[./]\\s*[\\p{L}#]+){0,4})\\b"
        ).matcher(headLine);
        if (role.find() && looksLikeName(role.group("name"))) {
            String job = tidy(role.group("role"));
            if (job.length() > 48) {
                job = job.substring(0, 48).trim();
            }
            return tidy(role.group("name")) + ", " + decapitalize(job);
        }
        head = headLine;

        if (parts.length > 1 && looksLikeName(head)) {
            return tidy(head) + ", " + decapitalize(tidy(parts[1]));
        }

        return tidy(shortLead(head));
    }

    private static String shortLead(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String cleaned = stripContacts(text);
        int cut = indexOfBreak(cleaned);
        String lead = cut < 0 ? cleaned : cleaned.substring(0, cut);
        lead = tidy(lead);
        if (lead.length() > 120) {
            lead = lead.substring(0, 117).trim() + "…";
        }
        return lead.replaceAll("[.!?…]+$", "").trim();
    }

    private static int indexOfBreak(String text) {
        int best = -1;
        for (String mark : new String[]{". ", "! ", "? ", " • ", " | "}) {
            int at = text.indexOf(mark);
            if (at > 20 && (best < 0 || at < best)) {
                best = at;
            }
        }
        return best;
    }

    private static String stripContacts(String text) {
        String cleaned = EMAIL.matcher(text).replaceAll(" ");
        cleaned = PHONE.matcher(cleaned).replaceAll(" ");
        cleaned = URL.matcher(cleaned).replaceAll(" ");
        return cleaned.replaceAll("\\s+", " ").trim();
    }

    private static boolean looksLikeName(String value) {
        String[] words = value.trim().split("\\s+");
        return words.length >= 2 && words.length <= 5 && value.length() <= 60;
    }

    private static String tidy(String value) {
        return value == null ? "" : value.replaceAll("\\s+", " ").trim();
    }

    private static String decapitalize(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return Character.toLowerCase(value.charAt(0)) + value.substring(1);
    }
}
