package dev.lastro.ai;

import org.springframework.ai.embedding.EmbeddingModel;

import java.util.List;

public final class OpenAiEmbedding implements EmbeddingPort {

    public static final int DIMENSIONS = 1536;

    private final EmbeddingModel model;

    public OpenAiEmbedding(EmbeddingModel model) {
        this.model = model;
    }

    @Override
    public String name() {
        return "openai";
    }

    @Override
    public float[] embed(String text) {
        return check(model.embed(text));
    }

    @Override
    public List<float[]> embedAll(List<String> texts) {
        if (texts.isEmpty()) {
            return List.of();
        }
        return model.embed(texts).stream().map(OpenAiEmbedding::check).toList();
    }

    private static float[] check(float[] vector) {
        int size = vector == null ? 0 : vector.length;
        if (size != DIMENSIONS) {
            throw new IllegalStateException(
                    "O embedding veio com " + size + " dimensões. O índice espera " + DIMENSIONS + "."
            );
        }
        return vector;
    }
}
