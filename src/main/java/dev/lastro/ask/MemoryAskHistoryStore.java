package dev.lastro.ask;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class MemoryAskHistoryStore implements AskHistoryStore {

    private static final int MAX_RECENT = 100;
    private final Deque<AskHistoryEntry> entries = new ArrayDeque<>();

    @Override
    public synchronized void add(AskHistoryEntry entry) {
        entries.addFirst(entry);
        while (entries.size() > MAX_RECENT) {
            entries.removeLast();
        }
    }

    @Override
    public synchronized List<AskHistoryEntry> recent() {
        return List.copyOf(entries);
    }
}
