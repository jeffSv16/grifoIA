package dev.lastro.usage;

import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

@Component
public class UsageLog {

    private static final int MAX_ENTRIES = 50;
    private final Deque<UsageEntry> entries = new ArrayDeque<>();

    public synchronized void add(UsageEntry entry) {
        entries.addFirst(entry);
        while (entries.size() > MAX_ENTRIES) {
            entries.removeLast();
        }
    }

    public synchronized List<UsageEntry> list() {
        return List.copyOf(entries);
    }
}
