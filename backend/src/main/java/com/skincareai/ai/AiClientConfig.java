
package com.skincareai.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.genai.Client;
import com.google.genai.types.HttpOptions;
import com.skincareai.config.AppProperties;

@Configuration
public class AiClientConfig {

    private static final Logger log =
            LoggerFactory.getLogger(AiClientConfig.class);

    @Bean
    AiClient aiClient(
            AppProperties appProperties,
            ObjectMapper objectMapper
    ) {
        AppProperties.Ai ai = appProperties.ai();

        if (ai.mock()) {
            log.info("AI service is in MOCK mode");
            return new MockAiClient();
        }

        if (ai.apiKey() == null || ai.apiKey().isBlank()) {
            throw new IllegalStateException(
                    "GEMINI_API_KEY must be configured when AI_MOCK=false"
            );
        }

        Client geminiClient = Client.builder()
                .apiKey(ai.apiKey())
                .httpOptions(
                        HttpOptions.builder()
                                .timeout(120_000)
                                .build()
                )
                .build();

        log.info("Using Gemini AI model: {}", ai.model());

        return new GeminiAiClient(
                geminiClient,
                ai.model(),
                objectMapper
        );
    }
}
