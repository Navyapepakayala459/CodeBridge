package com.codebridge.configuration;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Typed view of the "codebridge" section in application.yml. */
@ConfigurationProperties("codebridge")
public record CodeBridgeProperties(Admin admin, Ai ai, Judge0 judge0, RateLimit rateLimit) {

    public record Admin(String email, String password) {}

    public record Ai(String provider, int maxOutputTokens, int maxAttempts, Duration timeout, long dailyTokenLimit,
                     BigDecimal inputPricePerMillion, BigDecimal outputPricePerMillion,
                     Provider anthropic, Provider gemini, Provider openai) {
        public boolean hasPrices() {
            return inputPricePerMillion != null && outputPricePerMillion != null;
        }
    }

    public record Provider(String apiKey, String model, String baseUrl) {
        public boolean configured() {
            return apiKey != null && !apiKey.isBlank();
        }
    }

    public record Judge0(String baseUrl, String apiKey, String rapidapiHost, int cpuSeconds, int wallSeconds,
                         int memoryKb, int outputKb, Duration pollInterval, Duration timeout,
                         Map<String, Integer> languageIds) {
        public boolean configured() {
            return baseUrl != null && !baseUrl.isBlank();
        }
    }

    public record RateLimit(int loginPerMinute, int aiPerMinute, int executionPerMinute) {}
}
