package dev.lastro.usage;

import dev.lastro.ask.AskStatus;

import java.time.Instant;

public record UsageEntry(
        Instant at,
        AskStatus status,
        String provider,
        String promptVersion,
        int citationCount,
        Integer promptTokens,
        Integer completionTokens
) {
}
