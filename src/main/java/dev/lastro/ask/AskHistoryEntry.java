package dev.lastro.ask;

import java.time.Instant;

public record AskHistoryEntry(
        Instant at,
        String question,
        AskStatus status,
        String answer,
        String provider,
        String reason,
        String message
) {
}
