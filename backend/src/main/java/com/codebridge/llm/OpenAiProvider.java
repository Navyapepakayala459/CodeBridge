package com.codebridge.llm;

import com.codebridge.configuration.CodeBridgeProperties;
import com.codebridge.llm.LlmException.Reason;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/** OpenAI through the Responses REST endpoint. */
@Component
public class OpenAiProvider extends RestLlmProvider {
    public OpenAiProvider(CodeBridgeProperties properties) {
        super(properties, properties.ai().openai());
    }

    @Override
    public String name() {
        return "openai";
    }

    @Override
    public Reply complete(Request request) {
        JsonNode answer = post("/v1/responses", h -> h.setBearerAuth(config.apiKey()), Map.of(
                "model", config.model(),
                "store", false,
                "max_output_tokens", request.maxOutputTokens(),
                "input", List.of(
                        Map.of("role", "system", "content", request.system()),
                        Map.of("role", "user", "content", request.user())),
                "text", Map.of("format", Map.of("type", "json_schema", "name", request.schemaName().replace('-', '_'),
                        "strict", true, "schema", request.schema()))));
        var text = new StringBuilder();
        boolean refused = false;
        for (JsonNode item : answer.path("output")) {
            for (JsonNode part : item.path("content")) {
                refused |= part.path("type").asString("").equals("refusal");
                if (part.path("type").asString("").equals("output_text")) {
                    text.append(part.path("text").asString(""));
                }
            }
        }
        JsonNode usage = answer.path("usage");
        var reply = new Reply(text.toString(), tokens(usage.path("input_tokens")), tokens(usage.path("output_tokens")));
        if (refused) {
            throw new LlmException(Reason.REFUSED, reply);
        }
        if (!answer.path("status").asString("").equals("completed")) {
            throw new LlmException(Reason.INVALID_RESPONSE, reply);
        }
        return reply;
    }
}
