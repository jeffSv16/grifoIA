package dev.lastro.usage;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@Component
public class UsageLog {

    private final UsageStore store;
    private final long tokenCeiling;
    private final Clock clock;

    @Autowired
    public UsageLog(UsageStore store, @Value("${lastro.cost.token-ceiling:0}") long tokenCeiling) {
        this(store, tokenCeiling, Clock.systemUTC());
    }

    UsageLog(UsageStore store, long tokenCeiling, Clock clock) {
        this.store = store;
        this.tokenCeiling = Math.max(0, tokenCeiling);
        this.clock = clock;
    }

    public void add(UsageEntry entry) {
        store.add(entry);
    }

    public List<UsageEntry> list() {
        return store.recent();
    }

    public long tokenCeiling() {
        return tokenCeiling;
    }

    public long usedTokensThisMonth() {
        return store.tokensSince(monthStart());
    }

    public boolean ceilingEnabled() {
        return tokenCeiling > 0;
    }

    public boolean overCeiling() {
        return ceilingEnabled() && usedTokensThisMonth() >= tokenCeiling;
    }

    public UsageReport report() {
        long used = usedTokensThisMonth();
        Long remaining = ceilingEnabled() ? Math.max(0, tokenCeiling - used) : null;
        return new UsageReport(tokenCeiling, used, remaining, store.recent());
    }

    private Instant monthStart() {
        LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        return today.withDayOfMonth(1).atStartOfDay().toInstant(ZoneOffset.UTC);
    }
}
