package dev.lastro.usage;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class MemoryUsageStore implements UsageStore {

    private static final int MAX_RECENT = 50;
    private final Deque<UsageEntry> entries = new ArrayDeque<>();

    @Override
    public synchronized void add(UsageEntry entry) {
        entries.addFirst(entry);
        while (entries.size() > MAX_RECENT) {
            entries.removeLast();
        }
    }

    @Override
    public synchronized List<UsageEntry> recent() {
        return List.copyOf(entries);
    }

    @Override
    public synchronized long tokensSince(Instant start) {
        long total = 0;
        for (UsageEntry entry : entries) {
            if (entry.at() != null && !entry.at().isBefore(start)) {
                long prompt = entry.promptTokens() == null ? 0 : entry.promptTokens();
                long completion = entry.completionTokens() == null ? 0 : entry.completionTokens();
                total += prompt + completion;
            }
        }
        return total;
    }
}
