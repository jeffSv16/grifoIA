package dev.lastro.documents;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DocumentConfig {

    @Bean
    TextChunker textChunker() {
        return new TextChunker(800, 120);
    }

    @Bean
    LexicalRanker lexicalRanker() {
        return new LexicalRanker();
    }
}
