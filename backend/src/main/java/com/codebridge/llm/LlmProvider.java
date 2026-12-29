package com.codebridge.llm;

import tools.jackson.databind.JsonNode;

/** One AI vendor. Each implementation asks for JSON that follows the given schema. */
public interface LlmProvider {
    /** The value of AI_PROVIDER that selects this provider. */
    String name();

    String model();

    boolean isConfigured();

    Reply complete(Request request) throws LlmException;

    record Request(String schemaName, JsonNode schema, String system, String user, int maxOutputTokens) {}

    /** Token counts are null when the vendor did not report them. */
    record Reply(String json, Long inputTokens, Long outputTokens) {}
}
