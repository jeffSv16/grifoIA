package dev.lastro.ask;

import dev.lastro.ai.ChatPort;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class AskController {

    private final AskService askService;
    private final ChatPort chat;

    public AskController(AskService askService, ChatPort chat) {
        this.askService = askService;
        this.chat = chat;
    }

    @PostMapping("/api/asks")
    public ResponseEntity<AskOutcome> ask(@Valid @RequestBody AskRequest request) {
        AskOutcome outcome = askService.ask(request.question());
        int status = switch (outcome.status()) {
            case REJECTED, COST_CEILING -> 422;
            default -> 200;
        };
        return ResponseEntity.status(status).body(outcome);
    }

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of(
                "status", "up",
                "provider", chat.name(),
                "promptVersion", AskPrompt.VERSION
        );
    }

    public record AskRequest(
            @NotBlank @Size(max = 4000) String question
    ) {
    }
}
