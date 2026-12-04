package com.ssafy.studymate.config;

import jakarta.validation.constraints.*;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix="app.ai")
public record AiProperties(
    String apiKey,
    @NotBlank String baseUrl,
    @NotBlank String model,
    @Min(1) @Max(30) int connectTimeoutSeconds,
    @Min(1) @Max(180) int timeoutSeconds,
    @Min(256) @Max(16384) int maxOutputTokens,
    @Min(1) @Max(60) int requestsPerMinute,
    @Min(1) @Max(10) int maxConcurrentRequests) {
    public boolean configured() { return apiKey!=null && !apiKey.isBlank(); }
    @Override public String toString() { return "AiProperties[apiKey=REDACTED, model="+model+"]"; }
}
