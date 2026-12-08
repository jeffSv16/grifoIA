package dev.lastro.ai;

import dev.lastro.ask.DraftAnswer;

public record ChatReply(DraftAnswer draft, Integer promptTokens, Integer completionTokens) {
}
