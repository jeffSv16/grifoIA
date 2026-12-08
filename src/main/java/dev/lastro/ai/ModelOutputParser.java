package dev.lastro.ai;

import dev.lastro.ask.DraftAnswer;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

public final class ModelOutputParser {

    private final JsonMapper mapper;

    public ModelOutputParser(JsonMapper mapper) {
        this.mapper = mapper;
    }

    public DraftAnswer parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new UnreadableModelOutput("resposta vazia");
        }
        String json = objectOnly(stripFence(raw.trim()));
        try {
            DraftAnswer draft = mapper.readValue(json, DraftAnswer.class);
            List<String> citations = draft.citations() == null ? List.of() : draft.citations();
            return new DraftAnswer(draft.answer(), citations);
        } catch (JacksonException exception) {
            throw new UnreadableModelOutput("JSON inválido");
        }
    }

    private static String stripFence(String raw) {
        if (!raw.startsWith("```")) {
            return raw;
        }
        int firstNewline = raw.indexOf('\n');
        int lastFence = raw.lastIndexOf("```");
        if (firstNewline < 0 || lastFence <= firstNewline) {
            return raw;
        }
        return raw.substring(firstNewline + 1, lastFence).trim();
    }

    private static String objectOnly(String raw) {
        int start = raw.indexOf('{');
        int end = raw.lastIndexOf('}');
        if (start < 0 || end <= start) {
            return raw;
        }
        return raw.substring(start, end + 1);
    }
}
