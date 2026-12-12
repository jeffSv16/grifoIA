package dev.lastro.ask;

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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

@Component
@ConditionalOnProperty(prefix = "lastro", name = "store", havingValue = "memory", matchIfMissing = true)
public class FileAskHistoryStore implements AskHistoryStore {

    private static final int MAX_RECENT = 100;

    private final Path file;
    private final JsonMapper mapper;
    private final Deque<AskHistoryEntry> recent = new ArrayDeque<>();
    private final Object lock = new Object();

    public FileAskHistoryStore(
            @Value("${lastro.history.file:data/asks.jsonl}") String file,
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
    public void add(AskHistoryEntry entry) {
        synchronized (lock) {
            recent.addFirst(entry);
            while (recent.size() > MAX_RECENT) {
                recent.removeLast();
            }
            try {
                String line = mapper.writeValueAsString(entry) + "\n";
                Files.writeString(file, line, StandardCharsets.UTF_8, StandardOpenOption.APPEND);
            } catch (IOException | JacksonException exception) {
                throw new IllegalStateException("Não consegui gravar o histórico.", exception);
            }
        }
    }

    @Override
    public List<AskHistoryEntry> recent() {
        synchronized (lock) {
            return List.copyOf(recent);
        }
    }

    private void loadRecent() throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        List<AskHistoryEntry> loaded = new ArrayList<>();
        for (String line : lines) {
            if (line.isBlank()) {
                continue;
            }
            try {
                loaded.add(mapper.readValue(line, AskHistoryEntry.class));
            } catch (JacksonException ignored) {
                // linha antiga ou quebrada não derruba a subida
            }
        }
        int from = Math.max(0, loaded.size() - MAX_RECENT);
        for (int i = loaded.size() - 1; i >= from; i--) {
            recent.addLast(loaded.get(i));
        }
    }
}
