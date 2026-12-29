package com.codebridge.execution;

import com.codebridge.common.ApiException;
import com.codebridge.common.Texts;
import com.codebridge.configuration.CodeBridgeProperties;
import com.codebridge.configuration.HttpClients;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

/** Talks to the Judge0 REST API: create a batch of submissions, then poll until all of them are finished. */
@Slf4j
@Component
public class Judge0Client implements CodeExecutor {
    private static final int BATCH_LIMIT = 20;
    private static final int OUTPUT_CHARS = 20_000;
    private static final String FIELDS = "token,stdout,stderr,compile_output,message,status_id,time,memory";

    private final CodeBridgeProperties.Judge0 config;
    private final RestClient http;

    public Judge0Client(CodeBridgeProperties properties) {
        this.config = properties.judge0();
        this.http = config.configured() ? HttpClients.create(config.baseUrl(), Duration.ofSeconds(20)) : null;
    }

    @Override
    public boolean isConfigured() {
        return config.configured();
    }

    @Override
    public List<ExecutionOutcome> run(Language language, String source, List<String> inputs) {
        if (!isConfigured()) {
            throw ApiException.unavailable("JUDGE0_NOT_CONFIGURED",
                    "Code execution is not set up yet. Set CODE_RUNNER_URL, or start the app with Docker.");
        }
        long deadline = System.nanoTime() + config.timeout().toNanos();
        var outcomes = new ArrayList<ExecutionOutcome>();
        for (int from = 0; from < inputs.size(); from += BATCH_LIMIT) {
            var part = inputs.subList(from, Math.min(from + BATCH_LIMIT, inputs.size()));
            outcomes.addAll(await(submit(language, source, part), deadline));
        }
        return outcomes;
    }

    private List<String> submit(Language language, String source, List<String> inputs) {
        var submissions = inputs.stream().map(input -> Map.<String, Object>of(
                "language_id", config.languageIds().get(language.key()),
                "source_code", encode(source),
                "stdin", encode(input),
                "cpu_time_limit", config.cpuSeconds(),
                "wall_time_limit", config.wallSeconds(),
                "memory_limit", config.memoryKb(),
                "max_file_size", config.outputKb(),
                "enable_network", false)).toList();
        JsonNode created = call(() -> http.post().uri("/submissions/batch?base64_encoded=true")
                .headers(this::authenticate).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("submissions", submissions)).retrieve().body(JsonNode.class));
        var tokens = new ArrayList<String>();
        if (created != null) {
            created.forEach(item -> tokens.add(item.path("token").asString("")));
        }
        if (tokens.size() != inputs.size() || tokens.contains("")) {
            log.warn("The code runner did not accept the submission: {}", Texts.limit(String.valueOf(created), 300));
            throw failed();
        }
        return tokens;
    }

    private List<ExecutionOutcome> await(List<String> tokens, long deadline) {
        while (true) {
            pause();
            JsonNode answer = call(() -> http.get()
                    .uri("/submissions/batch?tokens={tokens}&base64_encoded=true&fields={fields}", String.join(",", tokens), FIELDS)
                    .headers(this::authenticate).retrieve().body(JsonNode.class));
            var byToken = new HashMap<String, JsonNode>();
            if (answer != null) {
                answer.path("submissions").forEach(s -> byToken.put(s.path("token").asString(""), s));
            }
            // Status 1 is "in queue" and 2 is "processing".
            boolean finished = tokens.stream().allMatch(t -> byToken.containsKey(t) && byToken.get(t).path("status_id").asInt(1) > 2);
            if (finished) {
                return tokens.stream().map(t -> toOutcome(byToken.get(t))).toList();
            }
            if (System.nanoTime() > deadline) {
                throw ApiException.unavailable("EXECUTION_TIMEOUT", "The code runner is busy and did not answer in time. Your code was not judged. Please try again.");
            }
        }
    }

    ExecutionOutcome toOutcome(JsonNode s) {
        String stdout = decode(s.path("stdout"));
        String error = (decode(s.path("stderr")) + "\n" + decode(s.path("message"))).strip();
        String compile = decode(s.path("compile_output"));
        Integer memory = s.path("memory").isNumber() ? s.path("memory").asInt() : null;
        String time = s.path("time").asString("");
        Integer timeMs = time.isBlank() ? null : (int) Math.round(Double.parseDouble(time) * 1000);
        Verdict verdict = switch (s.path("status_id").asInt()) {
            case 3, 4 -> Verdict.RAN; // this server compares the output itself
            case 5 -> Verdict.TIME_LIMIT_EXCEEDED;
            case 6 -> Verdict.COMPILATION_ERROR;
            case 8 -> Verdict.OUTPUT_LIMIT_EXCEEDED;
            case 7, 9, 10, 11, 12 -> ranOutOfMemory(error, memory) ? Verdict.MEMORY_LIMIT_EXCEEDED : Verdict.RUNTIME_ERROR;
            // 13 and 14 are failures inside Judge0, so the student must not be blamed for them.
            default -> throw failed();
        };
        return new ExecutionOutcome(verdict, stdout, Texts.limit(error, 4000), Texts.limit(compile, 4000), timeMs, memory);
    }

    /** Judge0 has no separate status for memory, so look at the measured memory and at typical messages. */
    private boolean ranOutOfMemory(String error, Integer memory) {
        return (memory != null && memory >= config.memoryKb() * 0.95) || error.contains("MemoryError")
                || error.contains("OutOfMemoryError") || error.contains("std::bad_alloc");
    }

    private JsonNode call(Supplier<JsonNode> request) {
        try {
            return request.get();
        } catch (HttpClientErrorException.TooManyRequests e) {
            throw ApiException.unavailable("EXECUTION_RATE_LIMITED", "The code runner has reached its request limit. Your code was not judged. Please try again later.");
        } catch (RestClientException e) {
            log.warn("The code runner request failed: {}", e.getClass().getSimpleName()
                    + (e instanceof RestClientResponseException h ? " " + h.getStatusCode() : ""));
            throw failed();
        }
    }

    private void authenticate(HttpHeaders headers) {
        if (config.apiKey() == null || config.apiKey().isBlank()) {
            return;
        }
        if (config.rapidapiHost() != null && !config.rapidapiHost().isBlank()) {
            headers.set("X-RapidAPI-Key", config.apiKey());
            headers.set("X-RapidAPI-Host", config.rapidapiHost());
        } else {
            headers.set("X-Auth-Token", config.apiKey());
        }
    }

    private void pause() {
        try {
            Thread.sleep(config.pollInterval());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw failed();
        }
    }

    private static ApiException failed() {
        return ApiException.unavailable("EXECUTION_FAILED", "The code runner is not available right now. Your code was not judged. Please try again.");
    }

    private static String encode(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(JsonNode node) {
        if (!node.isString()) {
            return "";
        }
        String text = new String(Base64.getMimeDecoder().decode(node.asString()), StandardCharsets.UTF_8);
        return Texts.limit(Texts.clean(text), OUTPUT_CHARS);
    }
}
