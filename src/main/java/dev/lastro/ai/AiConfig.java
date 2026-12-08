package dev.lastro.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.ai.chat.client.ChatClient;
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
}
