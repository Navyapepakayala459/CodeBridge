package com.codebridge.llm;

import com.codebridge.configuration.CodeBridgeProperties;
import com.codebridge.llm.LlmException.Reason;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/** Google Gemini through the generateContent REST endpoint. */
@Component
public class GeminiProvider extends RestLlmProvider {
    public GeminiProvider(CodeBridgeProperties properties) {
        super(properties, properties.ai().gemini());
    }

    @Override
    public String name() {
        return "gemini";
    }

    @Override
    public Reply complete(Request request) {
        JsonNode answer = post("/v1beta/models/{model}:generateContent", h -> h.set("x-goog-api-key", config.apiKey()), Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", request.system()))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", request.user())))),
                "generationConfig", Map.of(
                        "maxOutputTokens", request.maxOutputTokens(),
                        "responseFormat", Map.of("text", Map.of("mimeType", "APPLICATION_JSON", "schema", request.schema())))));
        JsonNode usage = answer.path("usageMetadata");
        JsonNode thoughts = usage.path("thoughtsTokenCount");
        Long output = tokens(usage.path("candidatesTokenCount"));
        if (thoughts.isNumber()) {
            output = (output == null ? 0 : output) + thoughts.asLong();
        }
        JsonNode candidate = answer.path("candidates").path(0);
        var text = new StringBuilder();
        candidate.path("content").path("parts").forEach(part -> {
            if (!part.path("thought").asBoolean(false)) {
                text.append(part.path("text").asString(""));
            }
        });
        var reply = new Reply(text.toString(), tokens(usage.path("promptTokenCount")), output);
        String finish = candidate.path("finishReason").asString("");
        if (candidate.isMissingNode() || finish.equals("SAFETY") || finish.equals("PROHIBITED_CONTENT")) {
            throw new LlmException(Reason.REFUSED, reply);
        }
        if (!finish.equals("STOP")) {
            throw new LlmException(Reason.INVALID_RESPONSE, reply);
        }
        return reply;
    }
}
