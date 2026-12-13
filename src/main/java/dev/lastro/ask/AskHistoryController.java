package dev.lastro.ask;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class AskHistoryController {

    private final AskHistoryStore history;

    public AskHistoryController(AskHistoryStore history) {
        this.history = history;
    }

    @GetMapping("/api/asks/history")
    public List<AskHistoryEntry> list() {
        return history.recent();
    }
}
