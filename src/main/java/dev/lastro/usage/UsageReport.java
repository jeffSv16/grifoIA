package dev.lastro.usage;

import java.util.List;

public record UsageReport(
        long tokenCeiling,
        long usedTokens,
        Long remainingTokens,
        List<UsageEntry> entries
) {
}
