package com.skincareai.ai;

import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/** Provider-independent data transfer objects for AI operations. */
public final class AiDtos {

    private AiDtos() {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record AnalysisResult(String skinType, double skinTypeConfidence, List<DetectedCondition> conditions,
                                 List<String> recommendations, String modelVersion) {
    }

    public record DetectedCondition(String name, double confidence) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ChatRequest(List<ChatMessage> messages, UserContext userContext) {
    }

    /** {@code role} is {@code "user"} or {@code "assistant"}. */
    public record ChatMessage(String role, String content) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record UserContext(String skinType, List<String> concerns) {
    }

    public record ChatResponse(String reply) {
    }
}
