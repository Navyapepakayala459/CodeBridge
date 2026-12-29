package com.codebridge.llm;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.core.JsonValue;
import com.anthropic.errors.AnthropicException;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.models.beta.AnthropicBeta;
import com.anthropic.models.beta.messages.BetaJsonOutputFormat;
import com.anthropic.models.beta.messages.BetaMessage;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaStopReason;
import com.anthropic.models.beta.messages.MessageCreateParams;
import com.codebridge.configuration.CodeBridgeProperties;
import com.codebridge.llm.LlmException.Reason;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/** Claude through the official Anthropic Java SDK. */
@Slf4j
@Component
public class AnthropicProvider implements LlmProvider {
    private final CodeBridgeProperties.Provider config;
    private final ObjectMapper json;
    private final AnthropicClient client;

    public AnthropicProvider(CodeBridgeProperties properties, ObjectMapper json) {
        this.config = properties.ai().anthropic();
        this.json = json;
        this.client = !config.configured() ? null : AnthropicOkHttpClient.builder()
                .apiKey(config.apiKey()).baseUrl(config.baseUrl())
                .timeout(properties.ai().timeout())
                .maxRetries(0) // LlmGateway does the retries, the same way for every vendor
                .build();
    }

    @Override
    public String name() {
        return "anthropic";
    }

    @Override
    public String model() {
        return config.model();
    }

    @Override
    public boolean isConfigured() {
        return config.configured();
    }

    @Override
    public Reply complete(Request request) {
        var schema = BetaJsonOutputFormat.Schema.builder();
        json.convertValue(request.schema(), new TypeReference<Map<String, Object>>() {})
                .forEach((key, value) -> schema.putAdditionalProperty(key, JsonValue.from(value)));
        var params = MessageCreateParams.builder()
                .model(config.model())
                .maxTokens(request.maxOutputTokens())
                .system(request.system())
                .addUserMessage(request.user())
                .outputConfig(BetaOutputConfig.builder()
                        .effort(BetaOutputConfig.Effort.MEDIUM)
                        .format(BetaJsonOutputFormat.builder().schema(schema.build()).build()).build());
        if (!config.model().contains("haiku")) {
            // If a safety filter stops the request, let the service answer with its default fallback model.
            params.addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01).fallbacksDefault();
        }
        BetaMessage message;
        try {
            message = client.beta().messages().create(params.build());
        } catch (RateLimitException e) {
            throw new LlmException(Reason.RATE_LIMITED);
        } catch (AnthropicServiceException e) {
            log.warn("Anthropic answered with status {}", e.statusCode());
            throw new LlmException(e.statusCode() >= 500 ? Reason.UNAVAILABLE : Reason.REJECTED);
        } catch (AnthropicIoException e) {
            throw LlmException.ofConnection(e);
        } catch (AnthropicException e) {
            log.warn("Anthropic call failed: {}", e.getClass().getSimpleName());
            throw new LlmException(Reason.UNAVAILABLE);
        }
        String text = message.content().stream().flatMap(block -> block.text().stream())
                .reduce((first, last) -> last).map(block -> block.text()).orElse("");
        var reply = new Reply(text, message.usage().inputTokens(), message.usage().outputTokens());
        var stop = message.stopReason().orElse(null);
        if (BetaStopReason.REFUSAL.equals(stop)) {
            throw new LlmException(Reason.REFUSED, reply);
        }
        if (!BetaStopReason.END_TURN.equals(stop)) {
            throw new LlmException(Reason.INVALID_RESPONSE, reply);
        }
        return reply;
    }
}
