package com.codebridge.llm;

import com.codebridge.configuration.CodeBridgeProperties;
import com.codebridge.configuration.HttpClients;
import com.codebridge.llm.LlmException.Reason;
import java.util.Map;
import java.util.function.Consumer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

/** Shared HTTP code for the vendors that are called through plain REST. */
@Slf4j
abstract class RestLlmProvider implements LlmProvider {
    protected final CodeBridgeProperties.Provider config;
    private final RestClient http;

    protected RestLlmProvider(CodeBridgeProperties properties, CodeBridgeProperties.Provider config) {
        this.config = config;
        this.http = config.configured() ? HttpClients.create(config.baseUrl(), properties.ai().timeout()) : null;
    }

    @Override
    public String model() {
        return config.model();
    }

    @Override
    public boolean isConfigured() {
        return config.configured();
    }

    protected JsonNode post(String path, Consumer<HttpHeaders> headers, Map<String, Object> body) {
        try {
            JsonNode answer = http.post().uri(path, config.model()).headers(headers)
                    .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(JsonNode.class);
            if (answer == null) {
                throw new LlmException(Reason.INVALID_RESPONSE);
            }
            return answer;
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            log.warn("{} answered with status {}", name(), status);
            throw new LlmException(status == 429 ? Reason.RATE_LIMITED : status >= 500 ? Reason.UNAVAILABLE : Reason.REJECTED);
        } catch (ResourceAccessException e) {
            throw LlmException.ofConnection(e);
        } catch (RestClientException e) {
            throw new LlmException(Reason.INVALID_RESPONSE);
        }
    }

    protected static Long tokens(JsonNode node) {
        return node.isNumber() ? node.asLong() : null;
    }
}
