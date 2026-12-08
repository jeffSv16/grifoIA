package dev.lastro.ai;

import dev.lastro.documents.Chunk;

import java.util.List;

public interface ChatPort {

    String name();

    ChatReply answer(String question, List<Chunk> context);
}
