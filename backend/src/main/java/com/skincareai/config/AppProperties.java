package com.skincareai.config;

import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @NotBlank String frontendUrl,
        @Valid @NotNull Cors cors,
        @Valid @NotNull Jwt jwt,
        @Valid @NotNull Admin admin,
        @Valid @NotNull Storage storage,
        @Valid @NotNull Ai ai,
        @Valid @NotNull Seed seed) {

    public record Cors(@NotNull List<String> allowedOrigins) {
    }

    public record Jwt(@NotBlank String secret, @NotNull Duration expiration) {
    }

    public record Admin(@NotBlank String email, @NotBlank String password, @NotBlank String displayName) {
    }

    public record Storage(@NotBlank String uploadDir, String cloudinaryUrl) {
        public boolean cloudinaryEnabled() {
            return cloudinaryUrl != null && !cloudinaryUrl.isBlank();
        }
    }

    public record Ai(
            boolean mock,
            String apiKey,
            @NotBlank String model,
            int chatHistoryLimit
    ) {
    }

    public record Seed(boolean products) {
    }
}
