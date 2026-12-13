package dev.lastro.usage;

import java.time.Instant;
import java.util.List;

public interface UsageStore {

    void add(UsageEntry entry);

    List<UsageEntry> recent();

    long tokensSince(Instant start);
}
