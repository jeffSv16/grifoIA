package dev.lastro.ai;

import dev.lastro.ask.AskPrompt;
import dev.lastro.documents.Chunk;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

public final class OpenAiChat implements ChatPort {

    private final ChatClient chatClient;
    private final ModelOutputParser parser;

    public OpenAiChat(ChatClient.Builder builder, JsonMapper mapper) {
        this.chatClient = builder.build();
        this.parser = new ModelOutputParser(mapper);
    }

    @Override
    public String name() {
        return "openai";
    }

    @Override
    public ChatReply answer(String question, List<Chunk> context) {
        ChatResponse response = chatClient.prompt()
                .system(AskPrompt.SYSTEM)
                .user(AskPrompt.user(question, context))
                .call()
                .chatResponse();
        if (response == null || response.getResult() == null || response.getResult().getOutput() == null) {
            throw new UnreadableModelOutput("sem conteúdo");
        }
        String text = response.getResult().getOutput().getText();
        Usage usage = response.getMetadata() == null ? null : response.getMetadata().getUsage();
        Integer promptTokens = usage == null ? null : usage.getPromptTokens();
        Integer completionTokens = usage == null ? null : usage.getCompletionTokens();
        return new ChatReply(parser.parse(text), promptTokens, completionTokens);
    }
}
