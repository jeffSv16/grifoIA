package dev.lastro.ai;

import java.util.List;
import java.util.Locale;

public final class FixedEmbedding implements EmbeddingPort {

    @Override
    public String name() {
        return "fixed";
    }

    @Override
    public float[] embed(String text) {
        float[] vector = new float[OpenAiEmbedding.DIMENSIONS];
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("prazo") || lower.contains("vencimento")) {
            vector[0] = 1f;
        }
        if (lower.contains("penalidade") || lower.contains("multa")) {
            vector[1] = 1f;
        }
        if (vector[0] == 0f && vector[1] == 0f) {
            vector[2] = 1f;
        }
        return vector;
    }

    @Override
    public List<float[]> embedAll(List<String> texts) {
        return texts.stream().map(this::embed).toList();
    }
}
