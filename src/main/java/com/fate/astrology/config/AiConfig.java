package com.fate.astrology.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class AiConfig {

    @Bean
    public WebClient aiWebClient() {
        // Стандартный локальный порт, на котором работает запущенная Ollama
        return WebClient.builder()
                .baseUrl("http://localhost:11434")
                .build();
    }
}
