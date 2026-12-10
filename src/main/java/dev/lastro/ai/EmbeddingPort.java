package dev.lastro.ai;

import java.util.List;

public interface EmbeddingPort {

    String name();

    float[] embed(String text);

    List<float[]> embedAll(List<String> texts);
}
