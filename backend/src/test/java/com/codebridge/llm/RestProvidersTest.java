package com.codebridge.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.codebridge.configuration.CodeBridgeProperties;
import com.codebridge.llm.LlmException.Reason;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** Checks the request and response format of the REST vendors against a local server. */
class RestProvidersTest {
    private final JsonMapper json = JsonMapper.builder().build();
    private final AtomicReference<String> path = new AtomicReference<>();
    private final AtomicReference<String> body = new AtomicReference<>();
    private HttpServer server;
    private int status = 200;
    private String answer = "";

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            path.set(exchange.getRequestURI().getPath());
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = answer.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private CodeBridgeProperties properties() {
        var provider = new CodeBridgeProperties.Provider("key", "test-model", "http://127.0.0.1:" + server.getAddress().getPort());
        return new CodeBridgeProperties(null, new CodeBridgeProperties.Ai("x", 100, 2, Duration.ofSeconds(5), 1, null, null,
                provider, provider, provider), null, null);
    }

    private LlmProvider.Request request() {
        return new LlmProvider.Request("code-review", new AiSchema(json).forVendor("code-review"), "system", "user", 100);
    }

    @Test
    void openAi() {
        answer = """
                {"status":"completed","output":[{"type":"reasoning"},{"type":"message","content":[{"type":"output_text","text":"{}"}]}],
                 "usage":{"input_tokens":7,"output_tokens":3}}""";
        var reply = new OpenAiProvider(properties()).complete(request());
        assertThat(reply).isEqualTo(new LlmProvider.Reply("{}", 7L, 3L));
        assertThat(path.get()).isEqualTo("/v1/responses");
        assertThat(json.readTree(body.get()).at("/text/format/name").asString()).isEqualTo("code_review");
        assertThat(body.get()).doesNotContain("\"maximum\"").contains("Between 0 and 100");
    }

    @Test
    void openAiRefusal() {
        answer = "{\"status\":\"completed\",\"output\":[{\"content\":[{\"type\":\"refusal\",\"refusal\":\"no\"}]}]}";
        assertThatThrownBy(() -> new OpenAiProvider(properties()).complete(request()))
                .isInstanceOfSatisfying(LlmException.class, e -> assertThat(e.getReason()).isEqualTo(Reason.REFUSED));
    }

    @Test
    void gemini() {
        answer = """
                {"candidates":[{"finishReason":"STOP","content":{"parts":[{"text":"skip","thought":true},{"text":"{}"}]}}],
                 "usageMetadata":{"promptTokenCount":5,"candidatesTokenCount":2,"thoughtsTokenCount":4}}""";
        var reply = new GeminiProvider(properties()).complete(request());
        assertThat(reply).isEqualTo(new LlmProvider.Reply("{}", 5L, 6L));
        assertThat(path.get()).isEqualTo("/v1beta/models/test-model:generateContent");
        assertThat(json.readTree(body.get()).at("/generationConfig/responseFormat/text/schema/type").asString()).isEqualTo("object");
    }

    @Test
    void errorsBecomeClearReasons() {
        status = 429;
        assertThatThrownBy(() -> new GeminiProvider(properties()).complete(request()))
                .isInstanceOfSatisfying(LlmException.class, e -> assertThat(e.getReason()).isEqualTo(Reason.RATE_LIMITED));
        status = 401;
        assertThatThrownBy(() -> new OpenAiProvider(properties()).complete(request()))
                .isInstanceOfSatisfying(LlmException.class, e -> assertThat(e.getReason()).isEqualTo(Reason.REJECTED));
    }
}
