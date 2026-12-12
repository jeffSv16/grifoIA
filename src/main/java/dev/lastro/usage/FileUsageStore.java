package dev.lastro.usage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

@Component
@ConditionalOnProperty(prefix = "lastro", name = "store", havingValue = "memory", matchIfMissing = true)
public class FileUsageStore implements UsageStore {

    private static final int MAX_RECENT = 50;

    private final Path file;
    private final JsonMapper mapper;
    private final Deque<UsageEntry> recent = new ArrayDeque<>();
    private final Object lock = new Object();

    public FileUsageStore(
            @Value("${lastro.usage.file:data/usage.jsonl}") String file,
            JsonMapper mapper
    ) throws IOException {
        this.file = Path.of(file);
        this.mapper = mapper;
        Files.createDirectories(this.file.getParent() == null ? Path.of(".") : this.file.getParent());
        if (!Files.exists(this.file)) {
            Files.createFile(this.file);
        }
        loadRecent();
    }

    @Override
    public void add(UsageEntry entry) {
        synchronized (lock) {
            recent.addFirst(entry);
            while (recent.size() > MAX_RECENT) {
                recent.removeLast();
            }
            try {
                String line = mapper.writeValueAsString(entry) + "\n";
                Files.writeString(file, line, StandardCharsets.UTF_8, StandardOpenOption.APPEND);
            } catch (IOException | JacksonException exception) {
                throw new IllegalStateException("Não consegui gravar o uso.", exception);
            }
        }
    }

    @Override
    public List<UsageEntry> recent() {
        synchronized (lock) {
            return List.copyOf(recent);
        }
    }

    @Override
    public long tokensSince(Instant start) {
        synchronized (lock) {
            long total = 0;
            try {
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    if (line.isBlank()) {
                        continue;
                    }
                    UsageEntry entry = mapper.readValue(line, UsageEntry.class);
                    if (entry.at() != null && !entry.at().isBefore(start)) {
                        total += tokensOf(entry);
                    }
                }
            } catch (IOException | JacksonException exception) {
                throw new IllegalStateException("Não consegui ler o uso.", exception);
            }
            return total;
        }
    }

    private void loadRecent() throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        List<UsageEntry> loaded = new ArrayList<>();
        for (String line : lines) {
            if (line.isBlank()) {
                continue;
            }
            try {
                loaded.add(mapper.readValue(line, UsageEntry.class));
            } catch (JacksonException ignored) {
                // linha antiga ou quebrada não derruba a subida
            }
        }
        int from = Math.max(0, loaded.size() - MAX_RECENT);
        for (int i = loaded.size() - 1; i >= from; i--) {
            recent.addLast(loaded.get(i));
        }
    }

    static long tokensOf(UsageEntry entry) {
        long prompt = entry.promptTokens() == null ? 0 : entry.promptTokens();
        long completion = entry.completionTokens() == null ? 0 : entry.completionTokens();
        return prompt + completion;
    }
}
