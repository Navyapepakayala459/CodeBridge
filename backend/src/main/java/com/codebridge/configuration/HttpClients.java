package com.codebridge.configuration;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Creates REST clients that always have timeouts. */
public final class HttpClients {
    private HttpClients() {}

    public static RestClient create(String baseUrl, Duration readTimeout) {
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(10)).build());
        factory.setReadTimeout(readTimeout);
        // Buffering sends a Content-Length header, which some servers and proxies require.
        return RestClient.builder().baseUrl(baseUrl.replaceAll("/+$", "")).requestFactory(new BufferingClientHttpRequestFactory(factory)).build();
    }
}
