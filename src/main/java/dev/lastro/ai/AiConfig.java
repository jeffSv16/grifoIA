package dev.lastro.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class AiConfig {

    @Bean
    @ConditionalOnProperty(prefix = "lastro.ai", name = "provider", havingValue = "local", matchIfMissing = true)
    ChatPort excerptChat() {
        return new ExcerptChat();
    }

    @Bean
    @ConditionalOnProperty(prefix = "lastro.ai", name = "provider", havingValue = "openai")
    ChatPort openAiChat(ChatClient.Builder builder, JsonMapper mapper) {
        return new OpenAiChat(builder, mapper);
    }

    @Bean
    @ConditionalOnProperty(prefix = "lastro.ai", name = "provider", havingValue = "gemini")
    ChatPort geminiChat(ChatClient.Builder builder, JsonMapper mapper) {
        return new GeminiChat(builder, mapper);
    }

    @Bean
    @ConditionalOnProperty(prefix = "lastro.ai", name = "embedding", havingValue = "openai")
    EmbeddingPort openAiEmbedding(EmbeddingModel model) {
        return new OpenAiEmbedding(model);
    }
}
