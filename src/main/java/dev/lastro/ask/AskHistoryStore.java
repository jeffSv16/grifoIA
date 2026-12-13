package dev.lastro.ask;

import java.util.List;

public interface AskHistoryStore {

    void add(AskHistoryEntry entry);

    List<AskHistoryEntry> recent();
}
