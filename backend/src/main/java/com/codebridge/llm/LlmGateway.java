package com.codebridge.llm;

import com.codebridge.common.Texts;
import com.codebridge.configuration.CodeBridgeProperties;
import com.codebridge.llm.LlmException.Reason;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

/**
 * The only way to call an AI. It picks the provider, enforces the daily token limit, retries a fixed number of times,
 * validates every answer, caches repeatable answers and records what was used.
 */
@Slf4j
@Service
public class LlmGateway {
    private static final Duration CACHE_LIFETIME = Duration.ofDays(30);

    private final CodeBridgeProperties.Ai config;
    private final LlmProvider provider;
    private final AiSchema schemas;
    private final AiUsageLogRepository usage;
    private final AiCacheRepository cache;
    private final ObjectMapper json;

    public LlmGateway(CodeBridgeProperties properties, List<LlmProvider> providers, AiSchema schemas,
                      AiUsageLogRepository usage, AiCacheRepository cache, ObjectMapper json) {
        this.config = properties.ai();
        this.provider = providers.stream().filter(p -> p.name().equalsIgnoreCase(config.provider())).findFirst()
                .orElseThrow(() -> new IllegalStateException("AI_PROVIDER must be anthropic, gemini or openai"));
        this.schemas = schemas;
        this.usage = usage;
        this.cache = cache;
        this.json = json;
    }

    /**
     * @param operation name shown in the usage dashboard
     * @param schema    file name in resources/schemas
     * @param cacheable true when the same question should give the same stored answer
     * @param check     extra rule on the parsed answer. It returns a complaint when the answer must not be used
     */
    public record Task<T>(String operation, String schema, String system, String user, boolean cacheable,
                          Class<T> type, Function<T, Optional<String>> check) {}

    public boolean isConfigured() {
        return provider.isConfigured();
    }

    public String providerName() {
        return provider.name();
    }

    public String model() {
        return provider.model();
    }

    public <T> T ask(Long userId, Task<T> task) {
        if (!provider.isConfigured()) {
            throw new LlmException(Reason.NOT_CONFIGURED);
        }
        String key = hash(String.join("\u0000", provider.name(), provider.model(), task.schema(), task.system(), task.user()));
        if (task.cacheable()) {
            var hit = cache.findByCacheKey(key).filter(c -> c.getUpdatedAt().isAfter(Instant.now().minus(CACHE_LIFETIME)));
            if (hit.isPresent()) {
                record(userId, task.operation(), AiUsageLog.Status.CACHED, null, 0, "");
                return json.readValue(hit.get().getResponse(), task.type());
            }
        }
        String user = task.user();
        for (int attempt = 1; ; attempt++) {
            checkBudget(userId);
            long start = System.nanoTime();
            try {
                var reply = provider.complete(new LlmProvider.Request(task.schema(), schemas.forVendor(task.schema()),
                        task.system(), user, config.maxOutputTokens()));
                String complaint = complaint(task, reply);
                if (complaint != null) {
                    user = task.user() + "\n\nYour previous answer was rejected: " + complaint + " Answer again and follow all rules.";
                    throw new LlmException(Reason.INVALID_RESPONSE, reply);
                }
                record(userId, task.operation(), AiUsageLog.Status.SUCCESS, reply, millisSince(start), "");
                if (task.cacheable()) {
                    store(key, reply.json());
                }
                return json.readValue(reply.json(), task.type());
            } catch (LlmException e) {
                record(userId, task.operation(), AiUsageLog.Status.ERROR, e.getBilled(), millisSince(start), e.getReason().name());
                if (!e.getReason().retryable() || attempt >= config.maxAttempts()) {
                    throw e;
                }
                pause(attempt);
            }
        }
    }

    private <T> String complaint(Task<T> task, LlmProvider.Reply reply) {
        var problems = schemas.validate(task.schema(), reply.json());
        if (!problems.isEmpty()) {
            log.warn("AI answer for {} does not follow the schema: {}", task.operation(), problems.getFirst());
            return "it does not follow the JSON schema (" + Texts.limit(problems.getFirst(), 200) + ").";
        }
        return task.check().apply(json.readValue(reply.json(), task.type())).orElse(null);
    }

    private void checkBudget(Long userId) {
        if (usage.tokensSince(userId, Instant.now().minus(Duration.ofDays(1))) >= config.dailyTokenLimit()) {
            throw new LlmException(Reason.BUDGET_EXCEEDED);
        }
    }

    private void record(Long userId, String operation, AiUsageLog.Status status, LlmProvider.Reply reply, int latency, String error) {
        var entry = new AiUsageLog();
        entry.setUserId(userId);
        entry.setOperation(operation);
        entry.setProvider(provider.name());
        entry.setModel(provider.model());
        entry.setStatus(status);
        entry.setLatencyMs(latency);
        entry.setError(error);
        if (reply != null) {
            entry.setInputTokens(reply.inputTokens());
            entry.setOutputTokens(reply.outputTokens());
            entry.setEstimatedCost(cost(reply));
        }
        usage.save(entry);
    }

    private BigDecimal cost(LlmProvider.Reply reply) {
        if (!config.hasPrices() || reply.inputTokens() == null || reply.outputTokens() == null) {
            return null;
        }
        return config.inputPricePerMillion().multiply(BigDecimal.valueOf(reply.inputTokens()))
                .add(config.outputPricePerMillion().multiply(BigDecimal.valueOf(reply.outputTokens())))
                .divide(BigDecimal.valueOf(1_000_000), 6, RoundingMode.HALF_UP);
    }

    private void store(String key, String response) {
        var entry = cache.findByCacheKey(key).orElseGet(AiCacheEntry::new);
        entry.setCacheKey(key);
        entry.setResponse(response);
        try {
            cache.save(entry);
        } catch (DataIntegrityViolationException e) {
            log.debug("Another request stored the same answer first");
        }
    }

    private static int millisSince(long start) {
        return (int) ((System.nanoTime() - start) / 1_000_000);
    }

    private static void pause(int attempt) {
        try {
            Thread.sleep(700L * attempt);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LlmException(Reason.UNAVAILABLE);
        }
    }

    private static String hash(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
